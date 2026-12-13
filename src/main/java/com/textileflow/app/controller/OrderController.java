package com.textileflow.app.controller;

import com.textileflow.app.domain.enums.OrderStatus;
import com.textileflow.app.dto.PortalDtos.*;
import com.textileflow.app.service.PipelineService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final PipelineService pipelineService;

    public OrderController(PipelineService pipelineService) {
        this.pipelineService = pipelineService;
    }

    @GetMapping
    public List<OrderDto> list(@RequestParam(required = false) OrderStatus status) {
        return pipelineService.listOrders(status);
    }

    @GetMapping("/{id}")
    public OrderDto get(@PathVariable Long id) {
        return pipelineService.getOrder(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public OrderDto create(@Valid @RequestBody OrderRequest req) {
        return pipelineService.createOrder(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public OrderDto update(@PathVariable Long id, @Valid @RequestBody OrderRequest req) {
        return pipelineService.updateOrder(id, req);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        pipelineService.deleteOrder(id);
    }
}
