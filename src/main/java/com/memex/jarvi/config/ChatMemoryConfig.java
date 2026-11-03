package com.memex.jarvi.config;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatMemoryConfig {

    /**
     * Rolling window of recent turns, persisted to SPRING_AI_CHAT_MEMORY by
     * the JDBC repository (schema created via
     * spring.ai.chat.memory.repository.jdbc.initialize-schema).
     *
     * Consumed only by the groqAgent ChatClient. Note this is the SECOND copy
     * of the conversation - the app's own chat_message table is what the API
     * and frontend read. Deleting a session has to clear both.
     *
     * maxMessages counts messages, not exchanges, so 20 is ~10 turns. Raising
     * it increases per-request token cost on every call.
     */
    @Bean
    ChatMemory chatMemory(JdbcChatMemoryRepository repository,
                          @Value("${jarvi.chat.memory.max-messages:20}") int maxMessages) {

        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(repository)
                .maxMessages(maxMessages)
                .build();
    }

}