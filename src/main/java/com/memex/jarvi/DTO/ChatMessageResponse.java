package com.memex.jarvi.DTO;

import com.memex.jarvi.Entities.ChatMessage;

import java.time.LocalDateTime;

public record ChatMessageResponse(
        Long id,
        String userContent,
        String assistantContent,
        LocalDateTime createdAt
) {
    public static ChatMessageResponse from(ChatMessage message) {
        return new ChatMessageResponse(
                message.getId(),
                message.getUserContent(),
                message.getLLMContent(),
                message.getCreatedAt()
        );
    }
}
