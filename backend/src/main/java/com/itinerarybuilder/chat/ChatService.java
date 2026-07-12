package com.itinerarybuilder.chat;

import com.itinerarybuilder.common.ApiException;
import com.itinerarybuilder.security.CurrentUserService;
import com.itinerarybuilder.user.AppUser;
import com.itinerarybuilder.user.AppUserRepository;
import com.itinerarybuilder.user.UserRole;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ChatService {
    private static final long MAX_ATTACHMENT_BYTES = 10 * 1024 * 1024;

    private final ChatConversationRepository conversations;
    private final ChatMessageRepository messages;
    private final AppUserRepository users;
    private final CurrentUserService currentUser;

    public ChatService(
            ChatConversationRepository conversations,
            ChatMessageRepository messages,
            AppUserRepository users,
            CurrentUserService currentUser
    ) {
        this.conversations = conversations;
        this.messages = messages;
        this.users = users;
        this.currentUser = currentUser;
    }

    @Transactional
    public List<ChatDtos.ChatConversationSummary> conversations() {
        return conversations(currentUser.requireUser());
    }

    @Transactional
    public List<ChatDtos.ChatConversationSummary> conversations(AppUser user) {
        List<ChatConversation> rows = ChatDtos.isAdmin(user)
                ? conversations.findAllByOrderByLastMessageAtDesc()
                : conversations.findFirstByAgentIdOrderByLastMessageAtDesc(user.getId()).stream().toList();
        return rows.stream().map(conversation -> summary(conversation, user)).toList();
    }

    @Transactional
    public ChatDtos.ChatThreadResponse adminThread() {
        AppUser user = currentUser.requireUser();
        if (user.getRole() != UserRole.AGENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only agents use the admin support chat.");
        }
        ChatConversation conversation = conversations.findFirstByAgentIdOrderByLastMessageAtDesc(user.getId())
                .orElseGet(() -> createAdminSupportConversation(user));
        return thread(conversation.getId(), user);
    }

    @Transactional
    public List<ChatDtos.ChatConversationSummary> search(String query) {
        AppUser user = currentUser.requireUser();
        if (!StringUtils.hasText(query)) {
            return conversations(user);
        }
        String like = "%" + query.trim().toLowerCase() + "%";
        List<ChatConversation> rows = ChatDtos.isAdmin(user)
                ? conversations.searchAll(like)
                : conversations.searchByAgent(user.getId(), like);
        return rows.stream().map(conversation -> summary(conversation, user)).toList();
    }

    @Transactional(readOnly = true)
    public ChatDtos.ChatThreadResponse thread(Long conversationId) {
        return thread(conversationId, currentUser.requireUser());
    }

    @Transactional(readOnly = true)
    public ChatDtos.ChatThreadResponse thread(Long conversationId, AppUser user) {
        ChatConversation conversation = requireConversation(conversationId, user);
        List<ChatMessage> conversationMessages = messages.findByConversationIdOrderByCreatedAtAsc(conversationId);
        return threadResponse(conversation, user, conversationMessages);
    }

    @Transactional
    public ChatDtos.ChatThreadResponse markRead(Long conversationId) {
        AppUser user = currentUser.requireUser();
        ChatConversation conversation = requireConversation(conversationId, user);
        List<ChatMessage> conversationMessages = messages.findByConversationIdOrderByCreatedAtAsc(conversationId);
        Instant readAt = Instant.now();
        conversationMessages.stream()
                .filter(message -> !message.getSender().getId().equals(user.getId()))
                .filter(message -> message.getReadAt() == null)
                .forEach(message -> message.setReadAt(readAt));
        return threadResponse(conversation, user, conversationMessages);
    }

    private ChatDtos.ChatThreadResponse threadResponse(
            ChatConversation conversation,
            AppUser user,
            List<ChatMessage> conversationMessages
    ) {
        return new ChatDtos.ChatThreadResponse(
                summary(conversation, user),
                conversationMessages.stream()
                        .map(ChatDtos.ChatMessageResponse::from)
                        .toList()
        );
    }

    @Transactional
    public ChatDtos.ChatThreadResponse start(ChatDtos.StartChatRequest request) {
        return start(currentUser.requireUser(), request);
    }

    @Transactional
    public ChatDtos.ChatThreadResponse start(AppUser user, ChatDtos.StartChatRequest request) {
        AppUser agent = resolveAgent(user, request.agentId());
        ChatConversation conversation = new ChatConversation();
        conversation.setAgent(agent);
        conversation.setAssignedAdmin(ChatDtos.isAdmin(user) ? user : null);
        conversation.setSubject(StringUtils.hasText(request.subject()) ? request.subject().trim() : "Agent support chat");
        conversation.setStatus(user.getRole() == UserRole.AGENT ? ChatStatus.WAITING_ADMIN : ChatStatus.WAITING_AGENT);
        conversation.setLastMessageAt(Instant.now());
        ChatConversation saved = conversations.save(conversation);
        addMessage(saved, user, request.message(), null);
        return thread(saved.getId(), user);
    }

    @Transactional
    public ChatDtos.ChatThreadResponse addMessage(Long conversationId, ChatDtos.SendChatMessageRequest request) {
        return addMessage(conversationId, currentUser.requireUser(), request.message(), request.replyToMessageId());
    }

    @Transactional
    public ChatDtos.ChatThreadResponse addMessage(Long conversationId, AppUser user, String body) {
        return addMessage(conversationId, user, body, null);
    }

    @Transactional
    public ChatDtos.ChatThreadResponse addMessage(Long conversationId, AppUser user, String body, Long replyToMessageId) {
        ChatConversation conversation = requireConversation(conversationId, user);
        if (ChatDtos.isAdmin(user)) {
            conversation.setAssignedAdmin(user);
            conversation.setStatus(ChatStatus.WAITING_AGENT);
        } else {
            conversation.setStatus(ChatStatus.WAITING_ADMIN);
        }
        addMessage(conversation, user, body, resolveReply(conversationId, replyToMessageId));
        return thread(conversationId, user);
    }

    @Transactional
    public ChatDtos.ChatThreadResponse addAttachment(Long conversationId, MultipartFile file) {
        AppUser user = currentUser.requireUser();
        ChatConversation conversation = requireConversation(conversationId, user);
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a file to share.");
        }
        if (file.getSize() > MAX_ATTACHMENT_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "File size must be 10 MB or less.");
        }
        if (ChatDtos.isAdmin(user)) {
            conversation.setAssignedAdmin(user);
            conversation.setStatus(ChatStatus.WAITING_AGENT);
        } else {
            conversation.setStatus(ChatStatus.WAITING_ADMIN);
        }
        try {
            ChatMessage message = new ChatMessage();
            message.setConversation(conversation);
            message.setSender(user);
            message.setSenderRole(user.getRole());
            message.setBody("Shared " + safeFilename(file.getOriginalFilename()));
            message.setDeliveredAt(Instant.now());
            message.setAttachmentFileName(safeFilename(file.getOriginalFilename()));
            message.setAttachmentContentType(StringUtils.hasText(file.getContentType()) ? file.getContentType() : "application/octet-stream");
            message.setAttachmentSize(file.getSize());
            message.setAttachmentData(file.getBytes());
            conversation.setLastMessageAt(Instant.now());
            conversations.save(conversation);
            messages.save(message);
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Could not read the uploaded file.");
        }
        return thread(conversationId, user);
    }

    @Transactional(readOnly = true)
    public AttachmentData attachment(Long messageId) {
        AppUser user = currentUser.requireUser();
        ChatMessage message = messages.findWithConversationById(messageId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Attachment not found."));
        requireConversation(message.getConversation().getId(), user);
        if (message.getAttachmentData() == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Attachment not found.");
        }
        return new AttachmentData(
                message.getAttachmentFileName(),
                message.getAttachmentContentType(),
                message.getAttachmentData()
        );
    }

    private void addMessage(ChatConversation conversation, AppUser sender, String body, ChatMessage replyTo) {
        if (!StringUtils.hasText(body)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Message is required.");
        }
        ChatMessage message = new ChatMessage();
        message.setConversation(conversation);
        message.setSender(sender);
        message.setSenderRole(sender.getRole());
        message.setBody(body.trim());
        message.setReplyTo(replyTo);
        message.setDeliveredAt(Instant.now());
        conversation.setLastMessageAt(Instant.now());
        conversations.save(conversation);
        messages.save(message);
    }

    private ChatConversation createAdminSupportConversation(AppUser agent) {
        ChatConversation conversation = new ChatConversation();
        conversation.setAgent(agent);
        conversation.setSubject("Admin support chat");
        conversation.setStatus(ChatStatus.OPEN);
        conversation.setLastMessageAt(Instant.now());
        return conversations.save(conversation);
    }

    private String safeFilename(String value) {
        if (!StringUtils.hasText(value)) {
            return "attachment";
        }
        String normalized = value.replace("\\", "/");
        return normalized.substring(normalized.lastIndexOf('/') + 1);
    }

    private AppUser resolveAgent(AppUser user, Long agentId) {
        if (user.getRole() == UserRole.AGENT) {
            return user;
        }
        if (!ChatDtos.isAdmin(user)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only agents and admins can use chat.");
        }
        if (agentId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Choose an agent for this chat.");
        }
        return users.findById(agentId)
                .filter(candidate -> candidate.getRole() == UserRole.AGENT)
                .filter(AppUser::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Agent not found."));
    }

    private ChatConversation requireConversation(Long conversationId, AppUser user) {
        ChatConversation conversation = conversations.findWithParticipantsById(conversationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Chat conversation not found."));
        if (!ChatDtos.isAdmin(user) && !conversation.getAgent().getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot access this chat conversation.");
        }
        return conversation;
    }

    private ChatMessage resolveReply(Long conversationId, Long replyToMessageId) {
        if (replyToMessageId == null) {
            return null;
        }
        return messages.findById(replyToMessageId)
                .filter(message -> message.getConversation().getId().equals(conversationId))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "The quoted message is no longer available."));
    }

    private ChatDtos.ChatConversationSummary summary(ChatConversation conversation, AppUser viewer) {
        ChatMessage lastMessage = messages.findTopByConversationIdOrderByCreatedAtDesc(conversation.getId()).orElse(null);
        long unreadCount = messages.countByConversationIdAndSenderIdNotAndReadAtIsNull(conversation.getId(), viewer.getId());
        return ChatDtos.ChatConversationSummary.from(conversation, lastMessage, unreadCount);
    }

    public record AttachmentData(String fileName, String contentType, byte[] data) {
    }
}
