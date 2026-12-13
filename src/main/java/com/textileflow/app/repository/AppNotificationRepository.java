package com.textileflow.app.repository;

import com.textileflow.app.domain.AppNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AppNotificationRepository extends JpaRepository<AppNotification, Long> {
    @Query("SELECT n FROM AppNotification n LEFT JOIN FETCH n.actor ORDER BY n.createdAt DESC")
    List<AppNotification> findAllWithActorOrderByCreatedAtDesc();

    long countByReadFlagFalse();

    @Modifying
    @Query("UPDATE AppNotification n SET n.actor = null WHERE n.actor.id = :userId")
    void clearActor(@Param("userId") Long userId);
}
