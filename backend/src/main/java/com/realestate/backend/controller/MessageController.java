package com.realestate.backend.controller;

import com.realestate.backend.dto.MessageDTO;
import com.realestate.backend.entity.Message;
import com.realestate.backend.service.MessageService;
import com.realestate.backend.service.MessageRateLimitException;
import org.springframework.security.core.Authentication;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    public record PresenceRequest(String tabId) {}

    @PostMapping("/conversation/{conversationId}/presence")
    public ResponseEntity<?> updatePresence(@PathVariable Long conversationId, @RequestBody PresenceRequest request, Authentication auth) {
        try {
            messageService.updatePresence(conversationId, auth.getName(), request.tabId(), true);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) { return ResponseEntity.badRequest().body(Map.of("message", e.getMessage())); }
    }

    @DeleteMapping("/conversation/{conversationId}/presence/{tabId}")
    public ResponseEntity<?> leaveConversation(@PathVariable Long conversationId, @PathVariable String tabId, Authentication auth) {
        try {
            messageService.updatePresence(conversationId, auth.getName(), tabId, false);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) { return ResponseEntity.badRequest().body(Map.of("message", e.getMessage())); }
    }

    @GetMapping("/unread-conversations/count")
    public Map<String, Long> countUnreadConversations(Authentication auth) {
        return Map.of("count", messageService.countUnreadConversations(auth.getName()));
    }

    @PostMapping
    public ResponseEntity<?> sendMessage(@RequestBody Message message, Authentication auth) {
        try {
            MessageDTO created = messageService.sendMessage(message, auth.getName());
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (MessageRateLimitException e) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/conversation/{conversationId}")
    public ResponseEntity<List<MessageDTO>> getMessagesByConversation(@PathVariable Long conversationId, Authentication auth) {
        try {
            return ResponseEntity.ok(messageService.getMessagesByConversationId(conversationId, auth.getName()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @PatchMapping("/conversation/{conversationId}/read")
    public ResponseEntity<Void> markMessagesAsRead(@PathVariable Long conversationId, @RequestParam(required = false) Long throughId, Authentication auth) {
        try {
            messageService.markMessagesAsRead(conversationId, auth.getName(), throughId);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }
}
