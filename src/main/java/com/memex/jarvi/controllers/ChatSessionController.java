package com.memex.jarvi.controllers;

import com.memex.jarvi.DTO.ChatMessageResponse;
import com.memex.jarvi.DTO.ChatSessionResponse;
import com.memex.jarvi.Services.chat.ChatSessionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/sessions")
public class ChatSessionController {

    private final ChatSessionService chatSessionService;

    public ChatSessionController(ChatSessionService chatSessionService) {
        this.chatSessionService = chatSessionService;
    }

    @GetMapping("/{sessionId}/messages")
    public List<ChatMessageResponse> getMessages(
            @PathVariable Long sessionId,
            Authentication authentication
    ) {

        String email = authentication.getName();

        return chatSessionService
                .getMessagesForUser(email, sessionId)
                .stream()
                .map(ChatMessageResponse::from)
                .toList();
    }

    @GetMapping("/getAllSessions")
    public List<ChatSessionResponse> getAllSessions(
            Authentication authentication
    ) {
        String email = authentication.getName();

        return chatSessionService
                .findChatSessionsByUserEmail(email)
                .stream()
                .map(ChatSessionResponse::from)
                .toList();
    }

    @GetMapping("/{sessionId}")
    public ChatSessionResponse getSessionById(
            @PathVariable Long sessionId,
            Authentication authentication
    ) {

        String email = authentication.getName();

        return ChatSessionResponse.from(
                chatSessionService.getSessionForUserEmail(
                        email,
                        sessionId
                )
        );
    }

    @DeleteMapping("/{sessionId}")
    public ResponseEntity<Void> deleteSessionById(
            @PathVariable Long sessionId,
            Authentication authentication
    ) {

        String email = authentication.getName();

        chatSessionService.deleteSessionForUserEmail(
                email,
                sessionId
        );

        return ResponseEntity.noContent().build();
    }
}
