package com.textileflow.app.domain;

import com.textileflow.app.domain.enums.InvoiceStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "tf_invoices")
public class BillingInvoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String invoiceNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private ProductionOrder order;

    @Column(nullable = false, length = 160)
    private String orderNameSnapshot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_user_id")
    private UserAccount customerUser;

    @Column(nullable = false, length = 140)
    private String customerName;

    @Column(length = 160)
    private String customerContact;

    @Column(nullable = false)
    private int quantityMeters;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal ratePerMeter = BigDecimal.ZERO;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal gstPercent = new BigDecimal("5.00");

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotalAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(nullable = false)
    private LocalDate issueDate = LocalDate.now();

    @Column(nullable = false)
    private LocalDate dueDate = LocalDate.now().plusDays(14);

    private LocalDate paidDate;

    @Column(length = 60)
    private String paymentMethod;

    @Column(length = 400)
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvoiceStatus status = InvoiceStatus.ISSUED;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    /** Recomputes subtotal, tax, and total from quantity, unit rate, discount, and GST percentage. */
    public void recalculateTotals() {
        BigDecimal qty = BigDecimal.valueOf(Math.max(0, quantityMeters));
        BigDecimal rate = ratePerMeter != null ? ratePerMeter.max(BigDecimal.ZERO) : BigDecimal.ZERO;
        BigDecimal discount = discountAmount != null ? discountAmount.max(BigDecimal.ZERO) : BigDecimal.ZERO;
        BigDecimal gst = gstPercent != null ? gstPercent.max(BigDecimal.ZERO) : BigDecimal.ZERO;

        this.subtotalAmount = qty.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal clampedDiscount = discount.min(this.subtotalAmount).setScale(2, RoundingMode.HALF_UP);
        this.discountAmount = clampedDiscount;

        BigDecimal taxable = this.subtotalAmount.subtract(clampedDiscount);
        this.taxAmount = taxable.multiply(gst)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        this.totalAmount = taxable.add(this.taxAmount).setScale(2, RoundingMode.HALF_UP);
    }

    public boolean isOverdue() {
        return status != InvoiceStatus.PAID
                && status != InvoiceStatus.DRAFT
                && dueDate != null
                && dueDate.isBefore(LocalDate.now());
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }
    public ProductionOrder getOrder() { return order; }
    public void setOrder(ProductionOrder order) { this.order = order; }
    public String getOrderNameSnapshot() { return orderNameSnapshot; }
    public void setOrderNameSnapshot(String orderNameSnapshot) { this.orderNameSnapshot = orderNameSnapshot; }
    public UserAccount getCustomerUser() { return customerUser; }
    public void setCustomerUser(UserAccount customerUser) { this.customerUser = customerUser; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getCustomerContact() { return customerContact; }
    public void setCustomerContact(String customerContact) { this.customerContact = customerContact; }
    public int getQuantityMeters() { return quantityMeters; }
    public void setQuantityMeters(int quantityMeters) { this.quantityMeters = quantityMeters; }
    public BigDecimal getRatePerMeter() { return ratePerMeter; }
    public void setRatePerMeter(BigDecimal ratePerMeter) { this.ratePerMeter = ratePerMeter; }
    public BigDecimal getGstPercent() { return gstPercent; }
    public void setGstPercent(BigDecimal gstPercent) { this.gstPercent = gstPercent; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(BigDecimal discountAmount) { this.discountAmount = discountAmount; }
    public BigDecimal getSubtotalAmount() { return subtotalAmount; }
    public void setSubtotalAmount(BigDecimal subtotalAmount) { this.subtotalAmount = subtotalAmount; }
    public BigDecimal getTaxAmount() { return taxAmount; }
    public void setTaxAmount(BigDecimal taxAmount) { this.taxAmount = taxAmount; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public LocalDate getIssueDate() { return issueDate; }
    public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public LocalDate getPaidDate() { return paidDate; }
    public void setPaidDate(LocalDate paidDate) { this.paidDate = paidDate; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public InvoiceStatus getStatus() { return status; }
    public void setStatus(InvoiceStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
