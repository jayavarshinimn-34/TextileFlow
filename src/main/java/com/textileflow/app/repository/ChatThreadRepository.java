package com.textileflow.app.repository;

import com.textileflow.app.domain.ChatThread;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatThreadRepository extends JpaRepository<ChatThread, Long> {
    List<ChatThread> findAllByOrderByLastMessageAtDesc();
}
