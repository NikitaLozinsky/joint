package org.milk13.joint.client.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.client.core.transport.WebSocketChannel;
import org.milk13.joint.protocol.JsonCodec;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.ProtocolException;
import org.milk13.joint.protocol.message.AckPayload;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ChatUpdatedPayload;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.protocol.message.MessageType;

class MessengerTest {

    @ParameterizedTest
    @ValueSource(ints = {599, 600, 601})
    void automaticallyRetriesOnlyOfflineMessagesYoungerThanTenMinutes(int ageSeconds) throws Exception {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-01-01T00:00:00Z"));
        Clock clock = new Clock() {
            @Override public ZoneId getZone() { return ZoneOffset.UTC; }
            @Override public Clock withZone(ZoneId zone) { return Clock.fixed(instant(), zone); }
            @Override public Instant instant() { return now.get(); }
        };
        LocalTransport transport = new LocalTransport();
        Messenger messenger = new Messenger(transport, new ServerAddress("test", "localhost", 27346),
                "writer", "test-token", new Messenger.Listener() { }, clock);
        try {
            messenger.send(1, "written offline");
            messenger.users("").get(5, TimeUnit.SECONDS);
            Messenger.Line failed = messenger.conversation(1).lines().get(0);
            assertThat(failed.failureCode()).isEqualTo(Messenger.FAILURE_OFFLINE);

            now.set(now.get().plusSeconds(ageSeconds));
            messenger.start();
            messenger.users("").get(5, TimeUnit.SECONDS);
            assertThat(messenger.state()).isEqualTo(Messenger.State.ONLINE);
            if (ageSeconds < 600) {
                assertThat(transport.messages).extracting(Envelope::id).containsExactly(failed.localId());
            } else {
                assertThat(transport.messages).isEmpty();
                assertThat(messenger.conversation(1).lines()).containsExactly(failed);
                messenger.retry(failed.localId());
                messenger.users("").get(5, TimeUnit.SECONDS);
                assertThat(transport.messages).extracting(Envelope::id).containsExactly(failed.localId());
            }
        } finally {
            messenger.closeAndWait(5_000);
        }
    }

    @Test
    void anotherSessionAdvancesReadMarkAndReconnectCatchesUp() throws Exception {
        LocalTransport transport = new LocalTransport();
        var messenger = new Messenger(transport, new ServerAddress("test", "localhost", 27346),
                "writer", "test-token", new Messenger.Listener() { });
        messenger.setAutoReconnect(false);
        try {
            transport.chats = transport.codec.toJson(List.of(summary(0, 2)));
            messenger.start();
            messenger.users("").get(5, TimeUnit.SECONDS);
            assertThat(messenger.unreadTotal()).isEqualTo(2);
            var socket = transport.listener;
            socket.onText(transport.codec.encode(Envelope.of(new ChatUpdatedPayload(summary(1, 1)))));
            socket.onText(transport.codec.encode(Envelope.of(new ChatUpdatedPayload(summary(0, 2)))));
            messenger.users("").get(5, TimeUnit.SECONDS);
            assertThat(messenger.unreadTotal()).isEqualTo(1);
            assertThat(messenger.chat(1).orElseThrow().lastReadMessageId()).isEqualTo(1);

            socket.onClosed(1001, "offline");
            messenger.users("").get(5, TimeUnit.SECONDS);
            assertThat(messenger.state()).isEqualTo(Messenger.State.OFFLINE);
            transport.chats = transport.codec.toJson(List.of(summary(2, 0)));
            messenger.reconnectNow();
            messenger.users("").get(5, TimeUnit.SECONDS);
            assertThat(transport.listener).isNotSameAs(socket);
            assertThat(messenger.state()).isEqualTo(Messenger.State.ONLINE);
            assertThat(messenger.unreadTotal()).isZero();
            assertThat(messenger.chat(1).orElseThrow().lastReadMessageId()).isEqualTo(2);

            // A delayed snapshot on the new socket must not undo the read mark loaded over REST.
            transport.listener.onText(transport.codec.encode(Envelope.of(new ChatUpdatedPayload(summary(1, 1)))));
            messenger.users("").get(5, TimeUnit.SECONDS);
            assertThat(messenger.chat(1).orElseThrow().lastReadMessageId()).isEqualTo(2);
            assertThat(messenger.unreadTotal()).isZero();
        } finally {
            messenger.closeAndWait(5_000);
        }
    }

    private static ChatSummary summary(long read, int unread) {
        var last = new ChatMessagePayload(2L, 1L, "author", "two", Instant.EPOCH);
        return new ChatSummary(1, "general", "general", null, null, List.of(), 2, last, unread, read);
    }

    /** No sockets: only the auth acknowledgement and REST state needed to finish connecting. */
    static class LocalTransport implements Transport {
        volatile WebSocketChannel.Listener listener;
        volatile String chats = "[{\"id\":1,\"kind\":\"general\",\"title\":\"general\"}]";
        private final JsonCodec codec = new JsonCodec();
        final List<Envelope> messages = new CopyOnWriteArrayList<>();

        @Override
        public HttpResult request(String method, URI uri, Map<String, String> headers, String body, Duration timeout) {
            return new HttpResult(200, switch (uri.getPath()) {
                case ProtocolConstants.ME_PATH -> "{\"username\":\"writer\",\"role\":\"member\"}";
                case ProtocolConstants.SERVER_INFO_PATH -> "{\"name\":\"test\",\"protocolVersion\":3}";
                case ProtocolConstants.CHATS_PATH -> chats;
                case ProtocolConstants.USERS_PATH -> "[]";
                default -> throw new AssertionError("Unexpected request: " + uri);
            });
        }

        @Override
        public WebSocketChannel openWebSocket(URI uri, Duration timeout, WebSocketChannel.Listener listener) {
            this.listener = listener;
            return new WebSocketChannel() {
                @Override
                public void send(String text) throws IOException {
                    try {
                        Envelope envelope = codec.decode(text);
                        if (envelope.type() == MessageType.AUTH) {
                            listener.onText(codec.encode(Envelope.of(new AckPayload(envelope.id()))));
                        } else {
                            messages.add(envelope);
                        }
                    } catch (ProtocolException e) {
                        throw new IOException(e);
                    }
                }

                @Override public void close() { }
                @Override public void abort() { }
                @Override public boolean isOpen() { return true; }
            };
        }
    }
}
