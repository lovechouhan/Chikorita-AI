package com.memex.jarvi.Services.memory;

import com.memex.jarvi.DTO.MemoryClassification;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class MemoryClassificationService {

    private final ChatClient chatClient;

    public MemoryClassificationService(
            @Qualifier("groqAI") ChatClient chatClient
    ) {
        this.chatClient = chatClient;
    }

    public MemoryClassification classify(String fact) {

        String prompt = """
        Extract memory information.

        Return ONLY JSON.

        Example:

        Input:
        My Favourite Actor is Salman Khan

        Output:
        {
          "memoryKey":"favorite_actor",
          "value":"Salman Khan"
        }

        Input:
        %s
        """.formatted(fact);

        return chatClient.prompt()
                .user(prompt)
                .call()
                .entity(MemoryClassification.class);
    }
}
