package com.itinerarybuilder.chat;

import com.itinerarybuilder.user.AppUser;
import com.itinerarybuilder.user.UserDtos;
import com.itinerarybuilder.user.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class ChatDtos {
    private ChatDtos() {
    }

    public record StartChatRequest(
            Long agentId,
            @Size(max = 180) String subject,
            @NotBlank @Size(max = 4000) String message
    ) {
    }

    public record SendChatMessageRequest(
            @NotBlank @Size(max = 4000) String message,
            Long replyToMessageId
    ) {
    }

    public enum DeliveryStatus {
        SENT,
        DELIVERED,
        READ
    }

    public record ChatConversationSummary(
            Long id,
            UserDtos.UserResponse agent,
            UserDtos.UserResponse assignedAdmin,
            String subject,
            ChatStatus status,
            String lastMessage,
            Instant lastMessageAt,
            Instant createdAt,
            long unreadCount
    ) {
        static ChatConversationSummary from(ChatConversation conversation, ChatMessage lastMessage, long unreadCount) {
            return new ChatConversationSummary(
                    conversation.getId(),
                    UserDtos.UserResponse.from(conversation.getAgent()),
                    conversation.getAssignedAdmin() == null ? null : UserDtos.UserResponse.from(conversation.getAssignedAdmin()),
                    conversation.getSubject(),
                    conversation.getStatus(),
                    lastMessage == null ? null : lastMessage.getBody(),
                    conversation.getLastMessageAt(),
                    conversation.getCreatedAt(),
                    unreadCount
            );
        }
    }

    public record ReplyPreview(
            Long id,
            String senderName,
            String body,
            String attachmentFileName
    ) {
    }

    public record ChatMessageResponse(
            Long id,
            Long conversationId,
            UserDtos.UserResponse sender,
            UserRole senderRole,
            String body,
            String attachmentFileName,
            String attachmentContentType,
            Long attachmentSize,
            String attachmentUrl,
            boolean imageAttachment,
            Instant createdAt,
            Instant deliveredAt,
            Instant readAt,
            DeliveryStatus deliveryStatus,
            ReplyPreview replyTo
    ) {
        static ChatMessageResponse from(ChatMessage message) {
            String contentType = message.getAttachmentContentType();
            DeliveryStatus deliveryStatus = message.getReadAt() != null
                    ? DeliveryStatus.READ
                    : message.getDeliveredAt() != null ? DeliveryStatus.DELIVERED : DeliveryStatus.SENT;
            ChatMessage reply = message.getReplyTo();
            return new ChatMessageResponse(
                    message.getId(),
                    message.getConversation().getId(),
                    UserDtos.UserResponse.from(message.getSender()),
                    message.getSenderRole(),
                    message.getBody(),
                    message.getAttachmentFileName(),
                    contentType,
                    message.getAttachmentSize(),
                    message.getAttachmentFileName() == null ? null : "/api/chat/attachments/" + message.getId(),
                    contentType != null && contentType.startsWith("image/"),
                    message.getCreatedAt(),
                    message.getDeliveredAt(),
                    message.getReadAt(),
                    deliveryStatus,
                    reply == null ? null : new ReplyPreview(
                            reply.getId(),
                            reply.getSender().getFullName(),
                            reply.getBody(),
                            reply.getAttachmentFileName()
                    )
            );
        }
    }

    public record ChatThreadResponse(
            ChatConversationSummary conversation,
            List<ChatMessageResponse> messages
    ) {
    }

    static boolean isAdmin(AppUser user) {
        return user.getRole() == UserRole.ADMIN || user.getRole() == UserRole.SUPER_ADMIN;
    }
}
