package com.textileflow.app.repository;

import com.textileflow.app.domain.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    @Query("SELECT m FROM ChatMessage m LEFT JOIN FETCH m.sender WHERE m.thread.id = :threadId ORDER BY m.sentAt ASC")
    List<ChatMessage> findByThreadIdWithSender(@Param("threadId") Long threadId);

    @Modifying
    @Query("UPDATE ChatMessage m SET m.sender = null WHERE m.sender.id = :userId")
    void clearSender(@Param("userId") Long userId);
}
