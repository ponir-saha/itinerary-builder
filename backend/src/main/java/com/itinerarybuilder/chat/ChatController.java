package com.itinerarybuilder.chat;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/chat")
@PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN', 'AGENT')")
public class ChatController {
    private final ChatService chatService;
    private final ChatWebSocketHandler chatWebSocketHandler;

    public ChatController(ChatService chatService, ChatWebSocketHandler chatWebSocketHandler) {
        this.chatService = chatService;
        this.chatWebSocketHandler = chatWebSocketHandler;
    }

    @GetMapping("/conversations")
    public List<ChatDtos.ChatConversationSummary> conversations() {
        return chatService.conversations();
    }

    @GetMapping("/conversations/search")
    public List<ChatDtos.ChatConversationSummary> search(@RequestParam(defaultValue = "") String q) {
        return chatService.search(q);
    }

    @GetMapping("/admin-thread")
    public ChatDtos.ChatThreadResponse adminThread() {
        return chatService.adminThread();
    }

    @PostMapping("/conversations")
    public ChatDtos.ChatThreadResponse start(@Valid @RequestBody ChatDtos.StartChatRequest request) {
        ChatDtos.ChatThreadResponse response = chatService.start(request);
        chatWebSocketHandler.publishConversation(response.conversation().id());
        return response;
    }

    @GetMapping("/conversations/{conversationId}")
    public ChatDtos.ChatThreadResponse thread(@PathVariable Long conversationId) {
        return chatService.thread(conversationId);
    }

    @PostMapping("/conversations/{conversationId}/messages")
    public ChatDtos.ChatThreadResponse message(
            @PathVariable Long conversationId,
            @Valid @RequestBody ChatDtos.SendChatMessageRequest request
    ) {
        ChatDtos.ChatThreadResponse response = chatService.addMessage(conversationId, request);
        chatWebSocketHandler.publishConversation(conversationId);
        return response;
    }

    @PostMapping("/conversations/{conversationId}/read")
    public ChatDtos.ChatThreadResponse markRead(@PathVariable Long conversationId) {
        return chatService.markRead(conversationId);
    }

    @PostMapping(value = "/conversations/{conversationId}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ChatDtos.ChatThreadResponse attachment(
            @PathVariable Long conversationId,
            @RequestParam MultipartFile file
    ) {
        ChatDtos.ChatThreadResponse response = chatService.addAttachment(conversationId, file);
        chatWebSocketHandler.publishConversation(conversationId);
        return response;
    }

    @GetMapping("/attachments/{messageId}")
    public ResponseEntity<byte[]> attachment(@PathVariable Long messageId) {
        ChatService.AttachmentData attachment = chatService.attachment(messageId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(attachment.fileName())
                        .build()
                        .toString())
                .contentType(MediaType.parseMediaType(attachment.contentType()))
                .body(attachment.data());
    }
}
