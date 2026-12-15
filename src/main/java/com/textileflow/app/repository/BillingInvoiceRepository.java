package com.textileflow.app.repository;

import com.textileflow.app.domain.BillingInvoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BillingInvoiceRepository extends JpaRepository<BillingInvoice, Long> {

    @Query("SELECT i FROM BillingInvoice i LEFT JOIN FETCH i.order LEFT JOIN FETCH i.customerUser ORDER BY i.issueDate DESC, i.id DESC")
    List<BillingInvoice> findAllWithRefsOrderByIssueDateDesc();

    @Query("SELECT i FROM BillingInvoice i LEFT JOIN FETCH i.order LEFT JOIN FETCH i.customerUser WHERE i.customerUser.id = :userId ORDER BY i.issueDate DESC, i.id DESC")
    List<BillingInvoice> findByCustomerUserIdWithRefsOrderByIssueDateDesc(@Param("userId") Long userId);

    @Query("SELECT i FROM BillingInvoice i LEFT JOIN FETCH i.order LEFT JOIN FETCH i.customerUser WHERE i.id = :id")
    Optional<BillingInvoice> findByIdWithRefs(@Param("id") Long id);

    boolean existsByInvoiceNumberIgnoreCase(String invoiceNumber);

    @Modifying
    @Query("UPDATE BillingInvoice i SET i.order = null WHERE i.order.id = :orderId")
    void clearOrder(@Param("orderId") Long orderId);

    @Modifying
    @Query("UPDATE BillingInvoice i SET i.customerUser = null WHERE i.customerUser.id = :userId")
    void clearCustomerUser(@Param("userId") Long userId);
}
