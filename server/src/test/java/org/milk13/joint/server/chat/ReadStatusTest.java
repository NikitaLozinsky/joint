package org.milk13.joint.server.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.nio.file.Path;
import java.time.Instant;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.protocol.message.ChatUpdatedPayload;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.server.auth.User;
import org.milk13.joint.server.realtime.ConnectionRegistry;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class ReadStatusTest {
    @Test
    void onlyAdvancingMarksReachAllSessionsOfTheReader(@TempDir Path dir) {
        var db = new DriverManagerDataSource("jdbc:sqlite:" + dir.resolve("read.db"));
        Flyway.configure().dataSource(db).load().migrate();
        var jdbc = JdbcClient.create(db);
        var chats = new ChatRepository(jdbc);
        var registry = new ConnectionRegistry();
        var service = new ChatService(chats, null, null, registry);
        long chat = chats.generalChatId();
        User reader = new User(1, "reader");
        User author = new User(2, "author");
        for (User user : java.util.List.of(reader, author)) {
            jdbc.sql("INSERT INTO users(id, username, password_hash, created_at) VALUES (?, ?, '', 0)")
                    .params(user.id(), user.username()).update();
            chats.addMember(chat, user.id(), Instant.EPOCH);
        }
        ClientConnection first = connect(registry, reader);
        ClientConnection second = connect(registry, reader);
        ClientConnection other = connect(registry, author);
        long one = chats.insertMessage(chat, author, "one", Instant.EPOCH, null).messageId();
        long two = chats.insertMessage(chat, author, "two", Instant.EPOCH, null).messageId();

        assertThatThrownBy(() -> service.markRead(new User(3, "outsider"), chat, one))
                .isInstanceOf(ChatException.class);
        service.markRead(reader, chat, one);
        service.markRead(reader, chat, one);
        service.markRead(reader, chat, Long.MAX_VALUE);
        service.markRead(reader, chat, one);

        var events = ArgumentCaptor.forClass(Envelope.class);
        verify(first, times(2)).send(events.capture());
        var updates = events.getAllValues().stream().map(e -> ((ChatUpdatedPayload) e.payload()).chat()).toList();
        assertThat(updates).extracting(c -> c.lastReadMessageId()).containsExactly(one, two);
        assertThat(updates).extracting(c -> c.unreadCount()).containsExactly(1, 0);
        assertThat(service.chatsOf(reader)).containsExactly(updates.get(1));
        var copies = ArgumentCaptor.forClass(Envelope.class);
        verify(second, times(2)).send(copies.capture());
        assertThat(copies.getAllValues()).isEqualTo(events.getAllValues());
        verify(other, never()).send(any());
    }

    private static ClientConnection connect(ConnectionRegistry registry, User user) {
        var client = mock(ClientConnection.class);
        when(client.user()).thenReturn(user);
        when(client.isOpen()).thenReturn(true);
        registry.connect(client);
        return client;
    }
}
