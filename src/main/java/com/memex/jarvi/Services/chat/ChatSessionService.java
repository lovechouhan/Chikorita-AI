package com.memex.jarvi.Services.chat;

import com.google.common.collect.Streams;
import com.memex.jarvi.Entities.ChatMessage;
import com.memex.jarvi.Entities.ChatSession;
import com.memex.jarvi.Entities.User;
import com.memex.jarvi.Repository.ChatMessageRepository;
import com.memex.jarvi.Repository.ChatSessionRepository;
import com.memex.jarvi.Repository.UserRepository;
import com.memex.jarvi.Services.document.DocumentService;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ChatSessionService {

    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final DocumentService documentService;
    private final ChatMemory chatMemory;
    private final UserRepository userRepository;

    public ChatSessionService(ChatSessionRepository chatSessionRepository,
                              ChatMessageRepository chatMessageRepository,
                              DocumentService documentService,
                              ChatMemory chatMemory,
                              UserRepository userRepository) {
        this.chatSessionRepository = chatSessionRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.documentService = documentService;
        this.chatMemory = chatMemory;
        this.userRepository = userRepository;
    }



//    public String sendMessage(Long sessionId, String message){
//        ChatSession session =
//                chatSessionRepository.findById(sessionId)
//                        .orElseThrow(() -> new IllegalArgumentException("Session not found"));
//
//        // USER message save
//        ChatMessage msg = new ChatMessage();
//
//        msg.setSession(session);
//
//        chatMessageRepository.save(msg);
//
//        // RAG / Hybrid answer
//        AskResponse response =
//                documentService.askDocs(message, null, 5);
//        ChatMessage assistantMsg = new ChatMessage();
//
//        assistantMsg.setSession(session);
//
//        chatMessageRepository.save(assistantMsg);
//        return response.getAnswer();
//    }



    public List<ChatMessage> getMessages(Long userId, Long sessionId){

        return chatMessageRepository.findByUserIdAndSessionId(userId, sessionId);
    }

    public void createNewChatSession(User user) {

        ChatSession chatSession = new ChatSession();
        chatSession.setUser(user);
        chatSessionRepository.save(chatSession);

    }

    public List<ChatSession> findChatSessionsByUserId(Long userId) {
        return chatSessionRepository.findChatSessionByUserId(userId);
    }

    public ChatSession getSessionById(Long sessionId) {

        return chatSessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found"));
    }

    public ChatSession getSessionForUser(Long userId, Long sessionId) {
        ChatSession session = getSessionById(sessionId);

        if (session.getUser() == null || !session.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Session not found for this user");
        }

        return session;
    }

    @Transactional
    public void deleteSessionForUser(Long userId, Long sessionId) {
        ChatSession session = getSessionForUser(userId, sessionId);
        chatMemory.clear(sessionId.toString());
        chatSessionRepository.delete(session);
    }

    /**
     * Derives a short title from the first user message.
     *
     * The explicit save() matters: this used to rely on open-session-in-view
     * flushing the dirty entity when some later repository call committed.
     * That was accidental, and it stopped happening once the message-save
     * ordering in AgentService changed.
     */
    @Transactional
    public void setSessionTitle(Long sessionId, String message) {
        ChatSession chatSession = getSessionById(sessionId);
        chatSession.setTitle(message.length()>20?message.substring(0,20):message);
        chatSessionRepository.save(chatSession);
    }

    public void saveSession(ChatSession chatSession) {
        chatSessionRepository.save(chatSession);
    }

    public List<ChatMessage> getMessagesForUser(String email, Long sessionId) {

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        getSessionForUser(user.getId(), sessionId);

        return chatMessageRepository.findByUserIdAndSessionId(
                user.getId(),
                sessionId
        );
    }

    public List<ChatSession> findChatSessionsByUserEmail(String email) {

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        return chatSessionRepository.findChatSessionByUserId(user.getId());
    }

    public ChatSession getSessionForUserEmail(
            String email,
            Long sessionId
    ) {

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        return getSessionForUser(user.getId(), sessionId);
    }

    @Transactional
    public void deleteSessionForUserEmail(
            String email,
            Long sessionId
    ) {

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        deleteSessionForUser(user.getId(), sessionId);
    }
}
