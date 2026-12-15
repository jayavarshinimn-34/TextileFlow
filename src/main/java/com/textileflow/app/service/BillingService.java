package com.textileflow.app.service;

import com.textileflow.app.domain.*;
import com.textileflow.app.domain.enums.InvoiceStatus;
import com.textileflow.app.domain.enums.NotificationType;
import com.textileflow.app.domain.enums.UserRole;
import com.textileflow.app.dto.PortalDtos.*;
import com.textileflow.app.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class BillingService {

    private final BillingInvoiceRepository invoiceRepo;
    private final ProductionOrderRepository orderRepo;
    private final UserAccountRepository userRepo;
    private final AppNotificationRepository notificationRepo;

    public BillingService(
            BillingInvoiceRepository invoiceRepo,
            ProductionOrderRepository orderRepo,
            UserAccountRepository userRepo,
            AppNotificationRepository notificationRepo) {
        this.invoiceRepo = invoiceRepo;
        this.orderRepo = orderRepo;
        this.userRepo = userRepo;
        this.notificationRepo = notificationRepo;
    }

    @Transactional(readOnly = true)
    public BillingListResponse listInvoices(InvoiceStatus statusFilter, UserAccount viewer) {
        ensureViewerCanAccessBilling(viewer);
        List<BillingInvoice> scoped = viewer.getRole().isAdmin()
                ? invoiceRepo.findAllWithRefsOrderByIssueDateDesc()
                : invoiceRepo.findByCustomerUserIdWithRefsOrderByIssueDateDesc(viewer.getId());

        BillingSummaryDto summary = buildSummary(scoped);
        List<InvoiceDto> filtered = scoped.stream()
                .filter(inv -> statusFilter == null || effectiveStatus(inv) == statusFilter)
                .map(this::toDto)
                .toList();

        return new BillingListResponse(summary, filtered);
    }

    @Transactional(readOnly = true)
    public InvoiceDto getInvoice(Long id, UserAccount viewer) {
        ensureViewerCanAccessBilling(viewer);
        BillingInvoice invoice = invoiceRepo.findByIdWithRefs(id)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found"));
        if (!viewer.getRole().isAdmin()) {
            Long ownerId = invoice.getCustomerUser() != null ? invoice.getCustomerUser().getId() : null;
            if (!Objects.equals(ownerId, viewer.getId())) {
                throw new AccessDeniedException("You can only view your own invoices");
            }
        }
        return toDto(invoice);
    }

    @Transactional
    public InvoiceDto createInvoice(InvoiceRequest req, UserAccount actor) {
        BillingInvoice invoice = new BillingInvoice();
        invoice.setInvoiceNumber(nextInvoiceNumber(req.issueDate().getYear()));
        applyRequest(invoice, req);
        invoice.setCreatedAt(LocalDateTime.now());
        invoice.setUpdatedAt(LocalDateTime.now());
        invoice = invoiceRepo.save(invoice);

        emitNotification(
                NotificationType.UPDATE,
                "Generated invoice " + invoice.getInvoiceNumber() + " for " + invoice.getCustomerName(),
                invoice.getOrderNameSnapshot(),
                actor
        );
        return toDto(invoice);
    }

    @Transactional
    public InvoiceDto updateInvoice(Long id, InvoiceRequest req) {
        BillingInvoice invoice = invoiceRepo.findByIdWithRefs(id)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found"));
        applyRequest(invoice, req);
        invoice.setUpdatedAt(LocalDateTime.now());
        return toDto(invoiceRepo.save(invoice));
    }

    @Transactional
    public InvoiceDto updateStatus(Long id, InvoiceStatusUpdateRequest req, UserAccount actor) {
        BillingInvoice invoice = invoiceRepo.findByIdWithRefs(id)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found"));
        invoice.setStatus(req.status());
        if (req.paymentMethod() != null && !req.paymentMethod().isBlank()) {
            invoice.setPaymentMethod(req.paymentMethod().trim());
        }
        if (req.status() == InvoiceStatus.PAID) {
            invoice.setPaidDate(req.paidDate() != null ? req.paidDate() : LocalDate.now());
        } else {
            invoice.setPaidDate(null);
        }
        invoice.setUpdatedAt(LocalDateTime.now());
        invoice = invoiceRepo.save(invoice);

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            emitNotification(
                    NotificationType.UPDATE,
                    "Invoice " + invoice.getInvoiceNumber() + " marked Paid (" + invoice.getTotalAmount() + ")",
                    invoice.getCustomerName(),
                    actor
            );
        }
        return toDto(invoice);
    }

    @Transactional
    public void deleteInvoice(Long id) {
        BillingInvoice invoice = invoiceRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found"));
        invoiceRepo.delete(invoice);
    }

    private void applyRequest(BillingInvoice invoice, InvoiceRequest req) {
        ProductionOrder order = null;
        if (req.orderId() != null) {
            order = orderRepo.findById(req.orderId())
                    .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        }
        UserAccount customerUser = null;
        if (req.customerUserId() != null) {
            customerUser = userRepo.findById(req.customerUserId())
                    .orElseThrow(() -> new IllegalArgumentException("Customer account not found"));
        }

        invoice.setOrder(order);
        if (order != null) {
            invoice.setOrderNameSnapshot(order.getName());
        } else if (req.orderName() != null && !req.orderName().isBlank()) {
            invoice.setOrderNameSnapshot(req.orderName().trim());
        } else {
            invoice.setOrderNameSnapshot("Direct textile batch");
        }

        invoice.setCustomerUser(customerUser);
        invoice.setCustomerName(req.customerName().trim());
        invoice.setCustomerContact(req.customerContact() != null ? req.customerContact().trim() : "");
        invoice.setQuantityMeters(req.quantityMeters());
        invoice.setRatePerMeter(req.ratePerMeter());
        invoice.setGstPercent(req.gstPercent());
        invoice.setDiscountAmount(req.discountAmount() != null ? req.discountAmount() : BigDecimal.ZERO);
        invoice.setIssueDate(req.issueDate());
        invoice.setDueDate(req.dueDate());
        invoice.setPaymentMethod(req.paymentMethod() != null ? req.paymentMethod().trim() : "");
        invoice.setNotes(req.notes() != null ? req.notes().trim() : "");

        InvoiceStatus nextStatus = req.status() != null ? req.status() : InvoiceStatus.ISSUED;
        invoice.setStatus(nextStatus);
        if (nextStatus == InvoiceStatus.PAID && invoice.getPaidDate() == null) {
            invoice.setPaidDate(LocalDate.now());
        } else if (nextStatus != InvoiceStatus.PAID) {
            invoice.setPaidDate(null);
        }
        invoice.recalculateTotals();
    }

    private String nextInvoiceNumber(int year) {
        long seq = invoiceRepo.count() + 1;
        String candidate;
        do {
            candidate = String.format("INV-%d-%03d", year, seq++);
        } while (invoiceRepo.existsByInvoiceNumberIgnoreCase(candidate));
        return candidate;
    }

    private InvoiceStatus effectiveStatus(BillingInvoice inv) {
        if (inv.isOverdue()) {
            return InvoiceStatus.OVERDUE;
        }
        return inv.getStatus();
    }

    private BillingSummaryDto buildSummary(List<BillingInvoice> invoices) {
        int totalInvoices = invoices.size();
        int paidCount = 0;
        int pendingCount = 0;
        int overdueCount = 0;
        BigDecimal totalBilled = BigDecimal.ZERO;
        BigDecimal totalCollected = BigDecimal.ZERO;
        BigDecimal totalPending = BigDecimal.ZERO;

        for (BillingInvoice inv : invoices) {
            InvoiceStatus effective = effectiveStatus(inv);
            BigDecimal amount = inv.getTotalAmount() != null ? inv.getTotalAmount() : BigDecimal.ZERO;
            if (effective != InvoiceStatus.DRAFT) {
                totalBilled = totalBilled.add(amount);
            }
            if (effective == InvoiceStatus.PAID) {
                paidCount++;
                totalCollected = totalCollected.add(amount);
            } else if (effective == InvoiceStatus.OVERDUE) {
                overdueCount++;
                pendingCount++;
                totalPending = totalPending.add(amount);
            } else if (effective == InvoiceStatus.ISSUED) {
                pendingCount++;
                totalPending = totalPending.add(amount);
            }
        }

        return new BillingSummaryDto(
                totalInvoices,
                paidCount,
                pendingCount,
                overdueCount,
                totalBilled.setScale(2, RoundingMode.HALF_UP),
                totalCollected.setScale(2, RoundingMode.HALF_UP),
                totalPending.setScale(2, RoundingMode.HALF_UP)
        );
    }

    private InvoiceDto toDto(BillingInvoice i) {
        InvoiceStatus effective = effectiveStatus(i);
        return new InvoiceDto(
                i.getId(),
                i.getInvoiceNumber(),
                i.getOrder() != null ? i.getOrder().getId() : null,
                i.getOrderNameSnapshot(),
                i.getCustomerUser() != null ? i.getCustomerUser().getId() : null,
                i.getCustomerName(),
                i.getCustomerContact(),
                i.getQuantityMeters(),
                i.getRatePerMeter(),
                i.getGstPercent(),
                i.getDiscountAmount(),
                i.getSubtotalAmount(),
                i.getTaxAmount(),
                i.getTotalAmount(),
                i.getIssueDate(),
                i.getDueDate(),
                i.getPaidDate(),
                i.getPaymentMethod(),
                i.getNotes(),
                effective,
                effective.getLabel(),
                effective == InvoiceStatus.OVERDUE
        );
    }

    private void ensureViewerCanAccessBilling(UserAccount viewer) {
        if (!viewer.getRole().isAdmin() && viewer.getRole() != UserRole.RETAILER) {
            throw new AccessDeniedException("E-Billing access is restricted to Admin and Retailer accounts");
        }
    }

    private void emitNotification(NotificationType type, String message, String subtext, UserAccount actor) {
        AppNotification n = new AppNotification();
        n.setType(type);
        n.setBadgeLabel(type.getLabel());
        n.setMessage(message);
        n.setSubtext(subtext);
        n.setActor(actor);
        n.setActorNameSnapshot(actor != null ? actor.getName() : "System");
        notificationRepo.save(n);
    }
}
