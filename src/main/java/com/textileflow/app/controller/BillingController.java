package com.textileflow.app.controller;

import com.textileflow.app.domain.UserAccount;
import com.textileflow.app.domain.enums.InvoiceStatus;
import com.textileflow.app.dto.PortalDtos.*;
import com.textileflow.app.service.BillingService;
import com.textileflow.app.service.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/billing")
public class BillingController {

    private final BillingService billingService;
    private final CurrentUserService currentUserService;

    public BillingController(BillingService billingService, CurrentUserService currentUserService) {
        this.billingService = billingService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public BillingListResponse list(@RequestParam(required = false) InvoiceStatus status) {
        UserAccount viewer = currentUserService.requireCurrentUser();
        return billingService.listInvoices(status, viewer);
    }

    @GetMapping("/{id}")
    public InvoiceDto get(@PathVariable Long id) {
        UserAccount viewer = currentUserService.requireCurrentUser();
        return billingService.getInvoice(id, viewer);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public InvoiceDto create(@Valid @RequestBody InvoiceRequest req) {
        UserAccount actor = currentUserService.requireCurrentUser();
        return billingService.createInvoice(req, actor);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public InvoiceDto update(@PathVariable Long id, @Valid @RequestBody InvoiceRequest req) {
        return billingService.updateInvoice(id, req);
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public InvoiceDto updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody InvoiceStatusUpdateRequest req) {
        UserAccount actor = currentUserService.requireCurrentUser();
        return billingService.updateStatus(id, req, actor);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        billingService.deleteInvoice(id);
    }
}
