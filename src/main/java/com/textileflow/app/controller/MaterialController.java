package com.textileflow.app.controller;

import com.textileflow.app.domain.AppNotification;
import com.textileflow.app.domain.MaterialItem;
import com.textileflow.app.domain.UserAccount;
import com.textileflow.app.domain.enums.MaterialStatus;
import com.textileflow.app.domain.enums.NotificationType;
import com.textileflow.app.domain.enums.ProductionStage;
import com.textileflow.app.dto.PortalDtos.*;
import com.textileflow.app.repository.AppNotificationRepository;
import com.textileflow.app.repository.MaterialItemRepository;
import com.textileflow.app.service.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/materials")
public class MaterialController {

    private final MaterialItemRepository materialRepo;
    private final AppNotificationRepository notificationRepo;
    private final CurrentUserService currentUserService;

    public MaterialController(
            MaterialItemRepository materialRepo,
            AppNotificationRepository notificationRepo,
            CurrentUserService currentUserService) {
        this.materialRepo = materialRepo;
        this.notificationRepo = notificationRepo;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public List<MaterialDto> list(@RequestParam(required = false) ProductionStage stage) {
        List<MaterialItem> items = stage == null
                ? materialRepo.findAllByOrderByIdAsc()
                : materialRepo.findByStageOrderByIdAsc(stage);
        return items.stream().map(this::toDto).toList();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public MaterialDto createOrRequest(@Valid @RequestBody MaterialRequest req) {
        MaterialItem item = new MaterialItem();
        item.setName(req.name().trim());
        item.setStage(req.stage());
        item.setUnit(req.unit().trim());
        item.setReceivedQty(req.receivedQty());
        item.setUsedQty(req.usedQty());
        item.setNeededQty(req.neededQty());
        item.setUpdatedAt(LocalDateTime.now());
        item = materialRepo.save(item);

        if (item.getStatus() == MaterialStatus.SHORTAGE) emitShortageNotification(item);
        return toDto(item);
    }

    @PutMapping("/{id}/adjust")
    @PreAuthorize("hasRole('ADMIN')")
    public MaterialDto adjust(@PathVariable Long id, @RequestBody MaterialAdjustmentRequest req) {
        MaterialItem item = materialRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Material not found"));
        item.setReceivedQty(Math.max(0, item.getReceivedQty() + req.addReceivedQty()));
        item.setUsedQty(Math.min(item.getReceivedQty(), Math.max(0, item.getUsedQty() + req.addUsedQty())));
        if (req.setNeededQty() != null) item.setNeededQty(Math.max(0, req.setNeededQty()));
        item.setUpdatedAt(LocalDateTime.now());
        item = materialRepo.save(item);

        if (item.getStatus() == MaterialStatus.SHORTAGE) emitShortageNotification(item);
        return toDto(item);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        materialRepo.deleteById(id);
    }

    private void emitShortageNotification(MaterialItem item) {
        UserAccount actor = currentUserService.requireCurrentUser();
        AppNotification n = new AppNotification();
        n.setType(NotificationType.SHORTAGE);
        n.setBadgeLabel(NotificationType.SHORTAGE.getLabel());
        n.setMessage(item.getName() + " is running low at " + item.getStage().getLabel());
        n.setSubtext("Materials");
        n.setActor(actor);
        n.setActorNameSnapshot(actor.getName());
        notificationRepo.save(n);
    }

    private MaterialDto toDto(MaterialItem m) {
        return new MaterialDto(
                m.getId(), m.getName(), m.getStage(), m.getStage().getLabel(), m.getUnit(),
                m.getReceivedQty(), m.getUsedQty(), m.getLeftQty(), m.getNeededQty(),
                m.getStatus(), m.getStatus().getLabel()
        );
    }
}
