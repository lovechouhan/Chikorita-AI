package com.memex.jarvi.Services.memory;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memex.jarvi.DTO.MemoryDecision;
import com.memex.jarvi.DTO.RememberFactRequest;
import com.memex.jarvi.Entities.Memory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

import static java.rmi.server.LogStream.log;

@Service
//@RequiredArgsConstructor
@Slf4j
public class MemoryDecisionService {

    @Qualifier("groqAI")
    private final ChatClient chatClient;
    public MemoryDecisionService(@Qualifier("groqAI") ChatClient chatClient, MemoryPromptFormatter formatter) {
        this.chatClient = chatClient;
        this.formatter = formatter;
    }
    private final MemoryPromptFormatter formatter;

    public MemoryDecision decide(
            RememberFactRequest request,
            List<Memory> candidates
    ) throws JsonProcessingException {

        PromptTemplate template =
                new PromptTemplate(
                        new ClassPathResource(
                                "Prompts/memory-decision.st"
                        )
                );

        String formattedMemories =
                formatter.format(candidates);

        Prompt prompt =
                template.create(
                        Map.of(

                                "existingMemories",
                                formattedMemories,

                                "candidateMemory",
                                request.fact()

                        )
                );

         log.debug(prompt.toString());
         log.debug(formattedMemories);

        MemoryDecision decision = chatClient.prompt(prompt)
                        .call()
                        .entity(MemoryDecision.class);

        System.out.println("=================================");
        System.out.println("MemoryDecision = " + decision);
        System.out.println("=================================");

        return decision;


    }

}
