package com.textileflow.app.repository;

import com.textileflow.app.domain.StageOutputLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StageOutputLogRepository extends JpaRepository<StageOutputLog, Long> {
    @Query("SELECT l FROM StageOutputLog l LEFT JOIN FETCH l.employee")
    List<StageOutputLog> findAllWithEmployee();

    @Modifying
    @Query("UPDATE StageOutputLog l SET l.employee = null WHERE l.employee.id = :userId")
    void clearEmployee(@Param("userId") Long userId);
}
