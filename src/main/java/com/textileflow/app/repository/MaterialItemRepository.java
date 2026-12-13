package com.textileflow.app.repository;

import com.textileflow.app.domain.MaterialItem;
import com.textileflow.app.domain.enums.ProductionStage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaterialItemRepository extends JpaRepository<MaterialItem, Long> {
    List<MaterialItem> findAllByOrderByIdAsc();
    List<MaterialItem> findByStageOrderByIdAsc(ProductionStage stage);
}
