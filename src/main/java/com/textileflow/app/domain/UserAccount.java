package com.textileflow.app.domain;

import com.textileflow.app.domain.enums.EmployeeStatus;
import com.textileflow.app.domain.enums.UserRole;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "tf_users")
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(length = 40)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private UserRole role = UserRole.WEAVER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EmployeeStatus status = EmployeeStatus.ACTIVE;

    @Column(nullable = false)
    private boolean alertOverdueTasks = true;

    @Column(nullable = false)
    private boolean alertShortages = true;

    @Column(nullable = false)
    private boolean sendDailySummary = true;

    @Column(nullable = false)
    private int productionGoalTarget = 7000;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public UserRole getRole() { return role; }
    public void setRole(UserRole role) { this.role = role; }
    public EmployeeStatus getStatus() { return status; }
    public void setStatus(EmployeeStatus status) { this.status = status; }
    public boolean isAlertOverdueTasks() { return alertOverdueTasks; }
    public void setAlertOverdueTasks(boolean alertOverdueTasks) { this.alertOverdueTasks = alertOverdueTasks; }
    public boolean isAlertShortages() { return alertShortages; }
    public void setAlertShortages(boolean alertShortages) { this.alertShortages = alertShortages; }
    public boolean isSendDailySummary() { return sendDailySummary; }
    public void setSendDailySummary(boolean sendDailySummary) { this.sendDailySummary = sendDailySummary; }
    public int getProductionGoalTarget() { return productionGoalTarget; }
    public void setProductionGoalTarget(int productionGoalTarget) { this.productionGoalTarget = productionGoalTarget; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
