package com.memex.jarvi.controllers;

import com.memex.jarvi.DTO.ChatRequest;
import com.memex.jarvi.Services.agent.AgentService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/chat")
//@RequiredArgsConstructor
public class ChatController {

    private final AgentService agentService;


    @Qualifier("groqAI")
    private final ChatClient chatClient;
    public ChatController(@Qualifier("groqAI") ChatClient chatClient, AgentService agentService) {
        this.chatClient = chatClient;
        this.agentService = agentService;
    }
    @GetMapping("/newChat")
    public ResponseEntity<String> newChat(
            Authentication authentication
    ) {
        String email = authentication.getName();

        String response = agentService.newChat(email);

        return ResponseEntity.ok(response);
    }


    @PostMapping
    public String chat(
            @RequestParam Long sessionId,
            @RequestBody ChatRequest request,
            Authentication authentication
    ) throws IOException {

        return agentService.chat(
                sessionId,
                request.message(),
                authentication
        );
    }




}