package com.memex.jarvi.Services.chat;

import com.memex.jarvi.Entities.ChatMessage;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class ConversationRewriteService {

    @Qualifier("groqAI")
    private final ChatClient chatClient;

    private final ChatMessageService chatMessageService;

    public ConversationRewriteService(@Qualifier("groqAI") ChatClient chatClient, ChatMessageService chatMessageService) {
        this.chatClient = chatClient;
        this.chatMessageService = chatMessageService;
    }

    // Folder on the classpath is "Prompts" (capital P). Lowercase resolves on
    // Windows but fails on Linux and inside the packaged jar.
    @Value("classpath:Prompts/conversation-rewrite.st")
    private Resource rewritePrompt;



    public String rewrite(
            Long sessionId,
            String query
    ) throws IOException {
        List<ChatMessage> history =
                chatMessageService
                        .getLastMessages(sessionId,8);

        StringBuilder historyText =
                new StringBuilder();

        for(ChatMessage msg : history){

            historyText.append("User: ")
                    .append(msg.getUserContent())
                    .append("\n");

            historyText.append("Assistant: ");
            if(msg.getLLMContent()!=null){
                historyText.append(msg.getLLMContent());
            }

            historyText.append("\n");
        }


        String rewriteSystemPrompt =
                new String(
                        rewritePrompt.getInputStream().readAllBytes(),
                        StandardCharsets.UTF_8
                );

        String rewritten = chatClient.prompt()
                .system(rewriteSystemPrompt)
                .user("""
              Conversation:
              %s

              Current Question:
              %s
              """.formatted(historyText, query))
                .call()
                .content();

        if(rewritten == null || rewritten.isBlank()){
            return query;
        }
        rewritten = rewritten.replaceAll("(?s)<think>.*?</think>", "").trim();
        return rewritten;
    }
}
