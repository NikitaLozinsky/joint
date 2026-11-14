package org.milk13.joint.server.config;

import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.server.chat.ChatWebSocketHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.standard.ServletServerContainerFactoryBean;

/** Registers the chat handler on {@code /ws} (plain WebSocket with JSON text messages, no STOMP). */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final ChatWebSocketHandler chatHandler;

    public WebSocketConfig(ChatWebSocketHandler chatHandler) {
        this.chatHandler = chatHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(chatHandler, ProtocolConstants.WEBSOCKET_PATH);
    }

    /**
     * Tomcat closes the connection when a message is larger than its buffer (8 KiB by default).
     * 64 KiB leaves room for the longest allowed chat message in any script, so a too-long text
     * gets a proper {@code error} reply instead of a closed connection.
     */
    @Bean
    public ServletServerContainerFactoryBean webSocketContainer() {
        ServletServerContainerFactoryBean container = new ServletServerContainerFactoryBean();
        container.setMaxTextMessageBufferSize(64 * 1024);
        return container;
    }
}
