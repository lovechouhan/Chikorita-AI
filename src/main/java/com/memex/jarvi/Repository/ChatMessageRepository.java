package com.memex.jarvi.Repository;

import com.memex.jarvi.Entities.ChatMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

//    List<ChatMessage> findBySessionIdOrderByCreatedAtAsc(Long sessionId);
//    Long countMessagesBySessionId(Long sessionId);

    @Query("""
       SELECT cm
       FROM ChatMessage cm
       WHERE cm.session.id = :chatSessionId
       AND cm.session.user.id = :userId
       ORDER BY cm.createdAt ASC, cm.id ASC
       """)
    List<ChatMessage> findByUserIdAndSessionId(
            @Param("userId") Long userId,
            @Param("chatSessionId") Long chatSessionId
    );

    /**
     * Most recent messages for a session, newest first.
     *
     * Replaces findTop8BySessionIdOrderByCreatedAtDesc: the "Top8" was baked
     * into the method name, so the caller's limit argument was silently
     * ignored. Pass PageRequest.of(0, limit) to actually honour it.
     *
     * id is a tiebreaker because MySQL DATETIME columns created by
     * ddl-auto=update have second precision, so two turns saved in the same
     * second would otherwise come back in an unstable order.
     */
    @Query("""
       SELECT cm
       FROM ChatMessage cm
       WHERE cm.session.id = :sessionId
       ORDER BY cm.createdAt DESC, cm.id DESC
       """)
    List<ChatMessage> findRecentBySessionId(
            @Param("sessionId") Long sessionId,
            Pageable pageable
    );

}