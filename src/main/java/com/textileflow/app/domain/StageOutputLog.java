package com.textileflow.app.domain;

import com.textileflow.app.domain.enums.ProductionStage;
import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "tf_stage_logs")
public class StageOutputLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private ProductionStage stage;

    @Column(nullable = false, length = 12)
    private String monthLabel;

    @Column(nullable = false)
    private int monthIndex;

    @Column(nullable = false)
    private int yearValue;

    @Column(nullable = false)
    private int outputMeters;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id")
    private UserAccount employee;

    @Column(nullable = false)
    private LocalDate recordedDate;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ProductionStage getStage() { return stage; }
    public void setStage(ProductionStage stage) { this.stage = stage; }
    public String getMonthLabel() { return monthLabel; }
    public void setMonthLabel(String monthLabel) { this.monthLabel = monthLabel; }
    public int getMonthIndex() { return monthIndex; }
    public void setMonthIndex(int monthIndex) { this.monthIndex = monthIndex; }
    public int getYearValue() { return yearValue; }
    public void setYearValue(int yearValue) { this.yearValue = yearValue; }
    public int getOutputMeters() { return outputMeters; }
    public void setOutputMeters(int outputMeters) { this.outputMeters = outputMeters; }
    public UserAccount getEmployee() { return employee; }
    public void setEmployee(UserAccount employee) { this.employee = employee; }
    public LocalDate getRecordedDate() { return recordedDate; }
    public void setRecordedDate(LocalDate recordedDate) { this.recordedDate = recordedDate; }
}
