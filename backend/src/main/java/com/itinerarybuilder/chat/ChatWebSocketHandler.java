package com.itinerarybuilder.chat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itinerarybuilder.security.JwtService;
import com.itinerarybuilder.user.AppUser;
import com.itinerarybuilder.user.AppUserRepository;
import com.itinerarybuilder.user.UserRole;
import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {
    private static final String USER_ATTRIBUTE = "chatUser";

    private final ChatService chatService;
    private final JwtService jwtService;
    private final AppUserRepository users;
    private final ObjectMapper json;
    private final Map<Long, Set<WebSocketSession>> sessionsByConversation = new ConcurrentHashMap<>();
    private final Set<WebSocketSession> adminSessions = ConcurrentHashMap.newKeySet();
    private final Set<WebSocketSession> allSessions = ConcurrentHashMap.newKeySet();

    public ChatWebSocketHandler(
            ChatService chatService,
            JwtService jwtService,
            AppUserRepository users,
            ObjectMapper json
    ) {
        this.chatService = chatService;
        this.jwtService = jwtService;
        this.users = users;
        this.json = json;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        AppUser user = authenticate(session.getUri());
        if (user == null) {
            session.close(CloseStatus.NOT_ACCEPTABLE.withReason("Valid login token required"));
            return;
        }
        session.getAttributes().put(USER_ATTRIBUTE, user);
        allSessions.add(session);
        if (isAdmin(user)) {
            adminSessions.add(session);
        }
        session.sendMessage(new TextMessage(json.writeValueAsString(Map.of(
                "type", "connected",
                "data", chatService.conversations(user)
        ))));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        AppUser user = currentUser(session);
        JsonNode node = json.readTree(message.getPayload());
        String type = node.path("type").asText();
        if ("list".equals(type)) {
            session.sendMessage(new TextMessage(json.writeValueAsString(Map.of("type", "conversation-list", "data", chatService.conversations(user)))));
            return;
        }
        if ("join".equals(type)) {
            Long conversationId = node.path("conversationId").asLong();
            join(session, conversationId);
            session.sendMessage(new TextMessage(json.writeValueAsString(Map.of("type", "thread", "data", chatService.thread(conversationId, user)))));
            return;
        }
        if ("start".equals(type)) {
            ChatDtos.StartChatRequest request = new ChatDtos.StartChatRequest(
                    node.path("agentId").isMissingNode() || node.path("agentId").isNull() ? null : node.path("agentId").asLong(),
                    node.path("subject").asText(null),
                    node.path("message").asText(null)
            );
            ChatDtos.ChatThreadResponse thread = chatService.start(user, request);
            join(session, thread.conversation().id());
            broadcastThread(thread.conversation().id());
            broadcastLists();
            return;
        }
        if ("message".equals(type)) {
            Long conversationId = node.path("conversationId").asLong();
            Long replyToMessageId = node.path("replyToMessageId").isMissingNode() || node.path("replyToMessageId").isNull()
                    ? null : node.path("replyToMessageId").asLong();
            chatService.addMessage(conversationId, user, node.path("message").asText(), replyToMessageId);
            join(session, conversationId);
            broadcastThread(conversationId);
            broadcastLists();
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        adminSessions.remove(session);
        allSessions.remove(session);
        sessionsByConversation.values().forEach(sessions -> sessions.remove(session));
    }

    private void join(WebSocketSession session, Long conversationId) {
        sessionsByConversation.computeIfAbsent(conversationId, ignored -> ConcurrentHashMap.newKeySet()).add(session);
    }

    private void broadcastThread(Long conversationId) throws IOException {
        Set<WebSocketSession> sessions = sessionsByConversation.get(conversationId);
        if (sessions == null) {
            return;
        }
        for (WebSocketSession session : Set.copyOf(sessions)) {
            if (!session.isOpen()) {
                sessions.remove(session);
                continue;
            }
            AppUser user = currentUser(session);
            send(session, Map.of("type", "thread", "data", chatService.thread(conversationId, user)));
        }
    }

    public void publishConversation(Long conversationId) {
        try {
            broadcastThread(conversationId);
            broadcastLists();
        } catch (IOException ignored) {
            // Broken sockets are removed on the next broadcast cycle.
        }
    }

    private void broadcastLists() throws IOException {
        for (WebSocketSession session : Set.copyOf(allSessions)) {
            if (!session.isOpen()) {
                allSessions.remove(session);
                adminSessions.remove(session);
                continue;
            }
            send(session, Map.of("type", "conversation-list", "data", chatService.conversations(currentUser(session))));
        }
    }

    private void send(WebSocketSession session, Map<String, Object> payload) throws IOException {
        session.sendMessage(new TextMessage(json.writeValueAsString(payload)));
    }

    private AppUser currentUser(WebSocketSession session) {
        Object value = session.getAttributes().get(USER_ATTRIBUTE);
        if (value instanceof AppUser user) {
            return user;
        }
        AppUser authenticated = authenticate(session.getUri());
        if (authenticated != null) {
            session.getAttributes().put(USER_ATTRIBUTE, authenticated);
            allSessions.add(session);
            if (isAdmin(authenticated)) {
                adminSessions.add(session);
            }
            return authenticated;
        }
        throw new IllegalStateException("Chat websocket session is not authenticated.");
    }

    private AppUser authenticate(URI uri) {
        String token = tokenFromQuery(uri == null ? null : uri.getRawQuery());
        if (token == null) {
            return null;
        }
        try {
            String email = jwtService.subject(token);
            return users.findByEmail(email).filter(AppUser::isActive).orElse(null);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private String tokenFromQuery(String query) {
        if (query == null || query.isBlank()) {
            return null;
        }
        for (String part : query.split("&")) {
            int index = part.indexOf('=');
            String key = index >= 0 ? part.substring(0, index) : part;
            if ("token".equals(key)) {
                String value = index >= 0 ? part.substring(index + 1) : "";
                return URLDecoder.decode(value, StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    private boolean isAdmin(AppUser user) {
        return user.getRole() == UserRole.ADMIN || user.getRole() == UserRole.SUPER_ADMIN;
    }
}
