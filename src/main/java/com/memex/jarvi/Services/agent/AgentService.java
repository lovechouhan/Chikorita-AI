package com.memex.jarvi.Services.agent;

import com.memex.jarvi.Entities.ChatMessage;
import com.memex.jarvi.Entities.ChatSession;
import com.memex.jarvi.Entities.User;
import com.memex.jarvi.Exceptions.AiServiceException;
import com.memex.jarvi.Services.chat.ChatMessageService;
import com.memex.jarvi.Services.chat.ChatSessionService;
import com.memex.jarvi.Services.chat.ConversationRewriteService;
import com.memex.jarvi.Services.memory.RewriteDecisionService;
import com.memex.jarvi.Services.user.UserServices;
import com.memex.jarvi.tool.*;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Map;

@Service
public class AgentService {

    /**
     * The memory-enabled client. Only this bean has MessageChatMemoryAdvisor,
     * so the CONVERSATION_ID param set below is actually consumed.
     */
    private final ChatClient groqAgentChatclient;

    /**
     * The rewrite pipeline is now redundant: the model receives real
     * conversation history, so it resolves "his age" or "what about her"
     * without a separate LLM round-trip, and it also handles follow-ups the
     * regex heuristics never matched ("say that shorter", "why?").
     *
     * Kept behind a flag rather than deleted so it can be switched back on
     * without a code change if history alone turns out to hurt tool routing.
     * Default OFF - do not run both paths for real users.
     */
    @Value("${jarvi.chat.rewrite-enabled:false}")
    private boolean rewriteEnabled;

    private final SearchMemoryTool searchMemoryTool;

    private final SearchDocumentTool searchDocumentTool;

    private final RememberUserFactTool rememberUserFactTool;

    private final ChatMessageService chatMessageService;

    private final ChatSessionService chatSessionService;

    private final UserServices userServices;

    private final ListMemoryTool listMemoryTool;

    private final DeleteMemoryTool deleteMemoryTool;

    private final ConversationRewriteService rewriteService;

    private final RewriteDecisionService rewriteDecisionService;

    private final WebSearchTool webSearchTool;

    public AgentService(@Qualifier("groqAgent") ChatClient groqAgentChatclient, SearchMemoryTool searchMemoryTool, SearchDocumentTool searchDocumentTool,
                        RememberUserFactTool rememberUserFactTool, ChatMessageService chatMessageService, ChatSessionService chatSessionService,
                        UserServices userServices, RewriteDecisionService rewriteDecisionService, DeleteMemoryTool deleteMemoryTool , ListMemoryTool listMemoryTool,
                        ConversationRewriteService rewriteService, WebSearchTool webSearchTool) {
        this.groqAgentChatclient = groqAgentChatclient;
        this.searchMemoryTool = searchMemoryTool;
        this.searchDocumentTool = searchDocumentTool;
        this.rememberUserFactTool = rememberUserFactTool;
        this.chatMessageService = chatMessageService;
        this.chatSessionService = chatSessionService;
        this.userServices = userServices;
        this.rewriteDecisionService = rewriteDecisionService;
        this.listMemoryTool = listMemoryTool;
        this.deleteMemoryTool = deleteMemoryTool;
        this.rewriteService = rewriteService;
        this.webSearchTool = webSearchTool;
    }



    public String chat(Long sessionId,
                       String message, Authentication authentication) throws IOException {

        // ChatRequest is a record, so a body of {} yields a null message.
        // Without this guard setSessionTitle's message.length() throws an NPE
        // after a junk null-content row has already been inserted.
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Message cannot be empty.");
        }

        String email = authentication.getName();

        ChatSession chatSession =
                chatSessionService.getSessionForUserEmail(email, sessionId);

        if (chatSession.getUser() == null) {
            throw new IllegalArgumentException(
                    "Session " + sessionId + " has no owner.");
        }

        Long userId = chatSession.getUser().getId();
        String processed = message;

        // Off by default. The chat memory advisor now supplies real history, so
        // this extra LLM hop is redundant - see the field comment.
        // Rewrite runs BEFORE persisting this turn, so the history it reads
        // contains only previous exchanges rather than the question itself.
        if (rewriteEnabled && rewriteDecisionService.shouldRewrite(message)) {

            processed =
                    rewriteService.rewrite(
                            sessionId,
                            message
                    );
        }

        // One row per exchange: created here with the user's text, completed
        // further down with the assistant reply. If the LLM call fails the row
        // survives with a null reply, so the user's message is never lost.
        ChatMessage turn =
                chatMessageService.saveUserMessage(message, sessionId);

        if(chatSession.getTitle()== null || chatSession.getTitle().isEmpty()){
            chatSessionService.setSessionTitle(sessionId, message);
        }

        System.out.println("PROCESSED = " + processed);
        System.out.println(
                "USER ID = " + userId
        );
        String response;
        try {
             response = groqAgentChatclient.prompt()

                    .user(processed)
                    .tools(searchMemoryTool, searchDocumentTool, rememberUserFactTool, deleteMemoryTool, listMemoryTool, webSearchTool)
                    .advisors(a ->
                            // Consumed by MessageChatMemoryAdvisor on the
                            // groqAgent client. Scoping history to the session
                            // is what keeps one user's turns out of another's.
                            a.param(ChatMemory.CONVERSATION_ID,
                                    sessionId.toString()
                            )
                    )
                    .toolContext(
                            Map.of(
                                    "userId", userId
                            )
                    )
                    .call()
                    .content();

        }catch (Exception e) {
            System.err.println("Error occurred while calling Groq AI: " + e.getMessage());
            throw new AiServiceException("AI service unavailable", e);
        }

        chatMessageService.attachLLMResponse(turn.getId(), response);

        System.out.println("FINAL RESPONSE = " + response);
        return response;
    }

    public String newChat(String email) {
        User user = userServices.findUserByEmail(email);

        if (user == null) {
            throw new IllegalArgumentException(
                    "No user found with email " + email);
        }

        ChatSession chatSession = new ChatSession();
        chatSession.setUser(user);
        chatSessionService.saveSession(chatSession);
        return  "New Session created with sessionId :- " + chatSession.getId();
    }


}
