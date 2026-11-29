package com.memex.jarvi.Services.chat;

import com.memex.jarvi.Entities.ChatSession;
import com.memex.jarvi.Entities.User;
import com.memex.jarvi.Repository.ChatMessageRepository;
import com.memex.jarvi.Repository.ChatSessionRepository;
import com.memex.jarvi.Services.document.DocumentService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.memory.ChatMemory;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChatSessionServiceTest {

//    private final ChatSessionRepository sessionRepository = mock(ChatSessionRepository.class);
//    private final ChatMemory chatMemory = mock(ChatMemory.class);
//    private final ChatSessionService service = new ChatSessionService(
//            sessionRepository,
//            mock(ChatMessageRepository.class),
//            mock(DocumentService.class),
//            chatMemory
//    );
//
//    @Test
//    void returnsSessionOnlyForItsOwner() {
//        ChatSession session = sessionOwnedBy(7L);
//        when(sessionRepository.findById(42L)).thenReturn(Optional.of(session));
//
//        assertSame(session, service.getSessionForUser(7L, 42L));
//    }
//
//    @Test
//    void rejectsSessionForAnotherUser() {
//        when(sessionRepository.findById(42L)).thenReturn(Optional.of(sessionOwnedBy(7L)));
//
//        assertThrows(IllegalArgumentException.class,
//                () -> service.getSessionForUser(8L, 42L));
//    }
//
//    @Test
//    void deletingSessionAlsoClearsItsConversationMemory() {
//        ChatSession session = sessionOwnedBy(7L);
//        when(sessionRepository.findById(42L)).thenReturn(Optional.of(session));
//
//        service.deleteSessionForUser(7L, 42L);
//
//        verify(chatMemory).clear("42");
//        verify(sessionRepository).delete(session);
//    }
//
//    private ChatSession sessionOwnedBy(Long userId) {
//        User user = new User();
//        user.setId(userId);
//
//        ChatSession session = new ChatSession();
//        session.setUser(user);
//        return session;
//    }
}
