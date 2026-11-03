package com.memex.jarvi.config;

import com.memex.jarvi.Prompts.SystemPrompt;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Two Groq-backed ChatClients, deliberately separated by whether they
 * participate in a conversation.
 *
 * The single client that used to serve both roles could not carry a chat
 * memory advisor safely: it is injected into ConversationRewriteService,
 * MemoryClassificationService, MemoryDecisionService and DocumentService,
 * none of which set a CONVERSATION_ID. A default-registered advisor would
 * have written all of their internal prompts into the shared "default"
 * conversation and then replayed that soup back to every later call.
 */
@Configuration
public class GroqConfigurations {

    /**
     * Conversational client - the only one with chat memory.
     *
     * Callers MUST set ChatMemory.CONVERSATION_ID as an advisor param
     * (AgentService uses the sessionId). Without it every caller shares the
     * single "default" conversation.
     */
    @Bean
    @Qualifier("groqAgent")
    public ChatClient groqAgentChatclient(OpenAiChatModel openAiChatModel,
                                          ChatMemory chatMemory) {
        return ChatClient.builder(openAiChatModel)
                .defaultSystem(SystemPrompt.systemPrompt)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build(),
                        new SimpleLoggerAdvisor()
                )
                .build();
    }

    /**
     * Stateless utility client for one-shot LLM calls: query rewriting,
     * memory classification, document Q&A. Each of those supplies its own
     * system prompt and must not see or contribute to conversation history.
     */
    @Bean
    @Qualifier("groqAI")
    public ChatClient groqAIChatclient(OpenAiChatModel openAiChatModel) {
        return ChatClient.builder(openAiChatModel)
                .defaultSystem(SystemPrompt.systemPrompt)
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();
    }

}
