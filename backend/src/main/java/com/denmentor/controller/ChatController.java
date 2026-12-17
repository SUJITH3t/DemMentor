package com.denmentor.controller;

import com.denmentor.common.ApiResponse;
import com.denmentor.dto.clinical.ClinicalDtos;
import com.denmentor.security.AuthenticatedUser;
import com.denmentor.security.TenantAccessService;
import com.denmentor.service.ChatService;
import com.denmentor.service.DocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final TenantAccessService tenantAccessService;

    @PostMapping("/conversations/with-patient/{patientId}")
    public ResponseEntity<ApiResponse<ClinicalDtos.ChatConversationResponse>> startWithPatient(@PathVariable UUID patientId) {
        return ResponseEntity.ok(ApiResponse.ok(chatService.startOrGetConversationForDoctor(patientId)));
    }

    @GetMapping("/conversations")
    public ResponseEntity<ApiResponse<List<ClinicalDtos.ChatConversationResponse>>> listConversations() {
        return ResponseEntity.ok(ApiResponse.ok(chatService.listConversations()));
    }

    @GetMapping("/conversations/{conversationId}/messages")
    public ResponseEntity<ApiResponse<List<ClinicalDtos.ChatMessageResponse>>> listMessages(@PathVariable UUID conversationId) {
        return ResponseEntity.ok(ApiResponse.ok(chatService.listMessages(conversationId)));
    }

    @PostMapping("/messages")
    public ResponseEntity<ApiResponse<ClinicalDtos.ChatMessageResponse>> sendMessage(
            @Valid @RequestBody ClinicalDtos.SendChatMessageRequest request
    ) {
        AuthenticatedUser auth = tenantAccessService.requireCurrentUser();
        return ResponseEntity.ok(ApiResponse.ok(
                chatService.sendTextMessage(request.getConversationId(), request.getContent(), auth)));
    }

    @PostMapping(value = "/conversations/{conversationId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ClinicalDtos.ChatMessageResponse>> sendImage(
            @PathVariable UUID conversationId,
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String caption
    ) {
        return ResponseEntity.ok(ApiResponse.ok(chatService.sendImageMessage(conversationId, file, caption)));
    }

    @GetMapping("/messages/{messageId}/attachment")
    public ResponseEntity<byte[]> downloadAttachment(@PathVariable UUID messageId) {
        DocumentService.FilePayload payload = chatService.loadAttachment(messageId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"attachment\"")
                .contentType(MediaType.parseMediaType(payload.contentType()))
                .body(payload.bytes());
    }

    @MessageMapping("/chat.send")
    public void handleWebSocketMessage(@Payload ClinicalDtos.SendChatMessageRequest request, Principal principal) {
        if (principal instanceof UsernamePasswordAuthenticationToken token
                && token.getPrincipal() instanceof AuthenticatedUser auth) {
            chatService.sendTextMessage(request.getConversationId(), request.getContent(), auth);
        }
    }
}

