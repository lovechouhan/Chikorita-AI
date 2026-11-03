package com.memex.jarvi.Repository;

import com.memex.jarvi.Entities.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatSessionRepository extends JpaRepository<ChatSession, Long> {

    @Query("""
       SELECT cs
       FROM ChatSession cs
       WHERE cs.user.id = :userId
       ORDER BY cs.updatedAt DESC
       """)
    List<ChatSession> findChatSessionByUserId(@Param("userId") Long userId);
}
