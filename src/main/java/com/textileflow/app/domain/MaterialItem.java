package com.textileflow.app.domain;

import com.textileflow.app.domain.enums.MaterialStatus;
import com.textileflow.app.domain.enums.ProductionStage;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "tf_materials")
public class MaterialItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private ProductionStage stage;

    @Column(nullable = false, length = 20)
    private String unit = "kg";

    @Column(nullable = false)
    private int receivedQty;

    @Column(nullable = false)
    private int usedQty;

    @Column(nullable = false)
    private int neededQty;

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public int getLeftQty() {
        return Math.max(0, receivedQty - usedQty);
    }

    public MaterialStatus getStatus() {
        return neededQty > 0 ? MaterialStatus.SHORTAGE : MaterialStatus.OK;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public ProductionStage getStage() { return stage; }
    public void setStage(ProductionStage stage) { this.stage = stage; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public int getReceivedQty() { return receivedQty; }
    public void setReceivedQty(int receivedQty) { this.receivedQty = receivedQty; }
    public int getUsedQty() { return usedQty; }
    public void setUsedQty(int usedQty) { this.usedQty = usedQty; }
    public int getNeededQty() { return neededQty; }
    public void setNeededQty(int neededQty) { this.neededQty = neededQty; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
