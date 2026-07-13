package com.itinerarybuilder.chat;

import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class ChatWebSocketConfig implements WebSocketConfigurer {
    private final ChatWebSocketHandler chatHandler;
    private final List<String> allowedOriginPatterns;

    public ChatWebSocketConfig(
            ChatWebSocketHandler chatHandler,
            @Value("${app.security.allowed-origin-patterns:http://localhost:*,http://127.0.0.1:*,https://*.ngrok-free.dev}") String allowedOriginPatterns
    ) {
        this.chatHandler = chatHandler;
        this.allowedOriginPatterns = Arrays.stream(allowedOriginPatterns.split(","))
                .map(String::trim)
                .filter(pattern -> !pattern.isBlank())
                .toList();
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(chatHandler, "/ws/chat")
                .setAllowedOriginPatterns(allowedOriginPatterns.toArray(String[]::new));
    }
}
