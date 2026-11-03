package com.memex.jarvi.Services.chat;

import com.memex.jarvi.Entities.ChatMessage;
import com.memex.jarvi.Repository.ChatMessageRepository;
import com.memex.jarvi.Repository.ChatSessionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class ChatMessageService {

    @Autowired
    private ChatSessionRepository chatSessionRepository;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    /**
     * Persists the user's turn and returns it so the assistant reply can be
     * attached to the SAME row later.
     *
     * One row per exchange. The old saveResponse() was called twice per turn -
     * once before the LLM call with a null reply and once after - which left a
     * junk half-row in the table that then leaked into rewrite history.
     */
    @Transactional
    public ChatMessage saveUserMessage(String userMsg, Long sessionId) {

        ChatMessage chatMessage = new ChatMessage();

        chatMessage.setUserContent(userMsg);
        chatMessage.setSession(
                chatSessionRepository.findById(sessionId)
                        .orElseThrow(() ->
                                new IllegalArgumentException("Session not found"))
        );
        // createdAt is set by @CreationTimestamp on insert.

        return chatMessageRepository.save(chatMessage);
    }

    /**
     * Fills in the assistant reply on an existing turn.
     */
    @Transactional
    public void attachLLMResponse(Long messageId, String llmContent) {

        ChatMessage chatMessage =
                chatMessageRepository.findById(messageId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Chat message not found: " + messageId));

        chatMessage.setLLMContent(llmContent);

        chatMessageRepository.save(chatMessage);
    }

    /**
     * Oldest-to-newest window of recent turns, for follow-up rewriting.
     * The limit argument is now actually applied.
     */
    public List<ChatMessage> getLastMessages(Long sessionId, int limit) {

        List<ChatMessage> messages =
                new ArrayList<>(
                        chatMessageRepository.findRecentBySessionId(
                                sessionId,
                                PageRequest.of(0, limit)
                        )
                );

        Collections.reverse(messages);

        return messages;
    }
}
