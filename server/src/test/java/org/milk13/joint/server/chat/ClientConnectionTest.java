package org.milk13.joint.server.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.milk13.joint.protocol.JsonCodec;
import org.milk13.joint.protocol.message.AckPayload;
import org.milk13.joint.protocol.message.Envelope;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

class ClientConnectionTest {
    @Test
    void shutdownClosesOnTheSenderImmediatelyAfterTheWriteInProgress() throws Exception {
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.isOpen()).thenReturn(true);
        var writing = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var writers = new ConcurrentLinkedQueue<Thread>();
        var codes = new ConcurrentLinkedQueue<Integer>();
        doAnswer(call -> {
            writers.add(Thread.currentThread());
            writing.countDown();
            assertThat(release.await(5, TimeUnit.SECONDS)).isTrue();
            return null;
        }).when(session).sendMessage(any());
        doAnswer(call -> {
            writers.add(Thread.currentThread());
            codes.add(call.<CloseStatus>getArgument(0).getCode());
            return null;
        }).when(session).close(any(CloseStatus.class));

        try (var timers = Executors.newSingleThreadScheduledExecutor()) {
            ClientConnection client = ClientConnection.open(session, new JsonCodec(), timers);
            try {
                Envelope ack = Envelope.of(new AckPayload("test"));
                client.send(ack);
                assertThat(writing.await(5, TimeUnit.SECONDS)).isTrue();
                client.send(ack);
                client.shutdown();
                client.send(ack);
            } finally {
                release.countDown();
                client.awaitSender(System.nanoTime() + TimeUnit.SECONDS.toNanos(5));
                client.stopSending();
            }
            assertThat(codes).containsExactly(1001);
            assertThat(writers).hasSize(2).containsOnly(writers.element());
        }
    }
}
