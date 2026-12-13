package com.textileflow.app.repository;

import com.textileflow.app.domain.ProductionOrder;
import com.textileflow.app.domain.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductionOrderRepository extends JpaRepository<ProductionOrder, Long> {
    List<ProductionOrder> findAllByOrderByDueDateAsc();
    List<ProductionOrder> findByStatusOrderByDueDateAsc(OrderStatus status);
    long countByStatusNot(OrderStatus status);
}
