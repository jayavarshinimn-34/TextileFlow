package com.textileflow.app.repository;

import com.textileflow.app.domain.UserAccount;
import com.textileflow.app.domain.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<UserAccount> findByRoleNotOrderByNameAsc(UserRole role);
    List<UserAccount> findByRoleOrderByNameAsc(UserRole role);
    long countByRoleNot(UserRole role);
}
