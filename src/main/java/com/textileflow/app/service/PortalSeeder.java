package com.textileflow.app.service;

import com.textileflow.app.domain.*;
import com.textileflow.app.domain.enums.*;
import com.textileflow.app.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class PortalSeeder implements CommandLineRunner {

    private final UserAccountRepository userRepo;
    private final ProductionOrderRepository orderRepo;
    private final ProductionTaskRepository taskRepo;
    private final MaterialItemRepository materialRepo;
    private final StageOutputLogRepository outputLogRepo;
    private final ChatThreadRepository chatThreadRepo;
    private final ChatMessageRepository chatMessageRepo;
    private final AppNotificationRepository notificationRepo;
    private final BillingInvoiceRepository invoiceRepo;
    private final PasswordEncoder passwordEncoder;

    public PortalSeeder(
            UserAccountRepository userRepo,
            ProductionOrderRepository orderRepo,
            ProductionTaskRepository taskRepo,
            MaterialItemRepository materialRepo,
            StageOutputLogRepository outputLogRepo,
            ChatThreadRepository chatThreadRepo,
            ChatMessageRepository chatMessageRepo,
            AppNotificationRepository notificationRepo,
            BillingInvoiceRepository invoiceRepo,
            PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.orderRepo = orderRepo;
        this.taskRepo = taskRepo;
        this.materialRepo = materialRepo;
        this.outputLogRepo = outputLogRepo;
        this.chatThreadRepo = chatThreadRepo;
        this.chatMessageRepo = chatMessageRepo;
        this.notificationRepo = notificationRepo;
        this.invoiceRepo = invoiceRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepo.count() == 0) {
            seedCorePortalData();
        }
        if (invoiceRepo.count() == 0) {
            seedDemoInvoices();
        }
    }

    private void seedCorePortalData() {

        String hash = passwordEncoder.encode("password123");

        UserAccount admin = saveUser("Admin", "admin@example.com", "98XXX 00000", UserRole.ADMIN, EmployeeStatus.ACTIVE, hash);
        UserAccount meena = saveUser("Meena", "meena@example.com", "98XXX 11111", UserRole.DYER, EmployeeStatus.ACTIVE, hash);
        UserAccount ravi = saveUser("Ravi", "ravi@example.com", "98XXX 22222", UserRole.WEAVER, EmployeeStatus.ACTIVE, hash);
        UserAccount kavitha = saveUser("Kavitha", "kavitha@example.com", "98XXX 33333", UserRole.WEAVER, EmployeeStatus.DELAYED, hash);
        UserAccount suresh = saveUser("Suresh", "suresh@example.com", "98XXX 44444", UserRole.SUPPLIER, EmployeeStatus.ACTIVE, hash);
        UserAccount lakshmi = saveUser("Lakshmi", "lakshmi@example.com", "98XXX 55555", UserRole.GARMENT_UNIT, EmployeeStatus.IDLE, hash);
        UserAccount anand = saveUser("Anand", "anand@example.com", "98XXX 66666", UserRole.RETAILER, EmployeeStatus.IDLE, hash);

        LocalDate today = LocalDate.now();

        ProductionOrder cottonSaree = saveOrder("Cotton saree batch", "100 m of cotton saree cloth", 100, today.plusDays(18), 40, OrderStatus.ON_TRACK);
        ProductionOrder silkDupatta = saveOrder("Silk dupatta set", "60 m of mulberry silk dupatta", 60, today.plusDays(7), 15, OrderStatus.DELAYED);
        ProductionOrder kurtaLot = saveOrder("Kurta fabric lot", "200 m of handspun kurta cloth", 200, today.minusDays(4), 100, OrderStatus.COMPLETED);
        ProductionOrder linenRun = saveOrder("Linen shirt run", "150 m of natural linen weave", 150, today.plusDays(23), 0, OrderStatus.NOT_STARTED);

        saveTask(cottonSaree, suresh, ProductionStage.YARN_SUPPLY, 100, 100, today.minusDays(4), today.minusDays(4), TaskStatus.DONE);
        saveTask(cottonSaree, meena, ProductionStage.DYEING, 100, 40, today.plusDays(4), null, TaskStatus.IN_PROGRESS);
        saveTask(cottonSaree, ravi, ProductionStage.WEAVING, 100, 0, today.plusDays(9), null, TaskStatus.NOT_STARTED);
        saveTask(cottonSaree, null, ProductionStage.FINISHING, 100, 0, today.plusDays(14), null, TaskStatus.NOT_STARTED);
        saveTask(cottonSaree, anand, ProductionStage.RETAIL, 100, 0, today.plusDays(18), null, TaskStatus.NOT_STARTED);

        saveTask(silkDupatta, suresh, ProductionStage.YARN_SUPPLY, 60, 60, today.minusDays(5), today.minusDays(5), TaskStatus.DONE);
        saveTask(silkDupatta, meena, ProductionStage.DYEING, 60, 9, today.plusDays(6), null, TaskStatus.IN_PROGRESS);
        saveTask(silkDupatta, kavitha, ProductionStage.WEAVING, 60, 9, today.minusDays(2), null, TaskStatus.DELAYED);
        saveTask(silkDupatta, lakshmi, ProductionStage.FINISHING, 60, 0, today.plusDays(10), null, TaskStatus.NOT_STARTED);
        saveTask(silkDupatta, anand, ProductionStage.RETAIL, 60, 0, today.plusDays(14), null, TaskStatus.NOT_STARTED);

        saveTask(kurtaLot, lakshmi, ProductionStage.FINISHING, 200, 200, today.minusDays(4), today.minusDays(4), TaskStatus.DONE);

        saveTask(linenRun, suresh, ProductionStage.YARN_SUPPLY, 150, 0, today.plusDays(8), null, TaskStatus.NOT_STARTED);
        saveTask(linenRun, ravi, ProductionStage.WEAVING, 150, 0, today.plusDays(16), null, TaskStatus.NOT_STARTED);

        saveMaterial("Cotton yarn", ProductionStage.DYEING, "kg", 500, 320, 0);
        saveMaterial("Reactive dye", ProductionStage.DYEING, "kg", 40, 38, 20);
        saveMaterial("Silk thread", ProductionStage.WEAVING, "kg", 120, 60, 40);
        saveMaterial("Packaging", ProductionStage.RETAIL, "pcs", 300, 20, 0);

        seedMonthLogs(ProductionStage.DYEING, meena, List.of(160, 210, 140, 310, 190, 230));
        seedMonthLogs(ProductionStage.WEAVING, ravi, List.of(130, 150, 220, 160, 210, 110));
        seedMonthLogs(ProductionStage.FINISHING, lakshmi, List.of(80, 110, 90, 120, 90, 120));
        seedMonthLogs(ProductionStage.YARN_SUPPLY, suresh, List.of(180, 190, 210, 230, 260, 300));

        ChatThread tMeena = saveThread("Meena", "Dyer", false, "Reactive dye is running low.", LocalDateTime.now().minusMinutes(2));
        saveMessage(tMeena, meena, "40 m dyed so far, the rest will be done tomorrow.", LocalDateTime.now().minusMinutes(18));
        saveMessage(tMeena, admin, "Thanks. Please update the quantity once it is dry.", LocalDateTime.now().minusMinutes(12));
        saveMessage(tMeena, meena, "Reactive dye is running low.", LocalDateTime.now().minusMinutes(2));

        ChatThread tRavi = saveThread("Ravi", "Weaver", false, "Started weaving", LocalDateTime.now().minusHours(1));
        saveMessage(tRavi, ravi, "Started weaving the cotton saree batch loom setup.", LocalDateTime.now().minusHours(1));

        ChatThread tGroup = saveThread("Cotton saree batch", "Group, 4 people", true, "Yarn batch verified and delivered to dyeing.", LocalDateTime.now().minusHours(3));
        saveMessage(tGroup, suresh, "Yarn batch verified and delivered to dyeing.", LocalDateTime.now().minusHours(3));

        saveNotification(NotificationType.OVERDUE, "Silk dupatta set: weaving is 2 days late", "Silk dupatta set", kavitha, LocalDateTime.now().minusMinutes(10));
        saveNotification(NotificationType.SHORTAGE, "Reactive dye is running low at Dyeing", "Materials", meena, LocalDateTime.now().minusHours(1));
        saveNotification(NotificationType.TASK_DONE, "Lakshmi finished Kurta fabric lot", "Kurta fabric lot", lakshmi, LocalDateTime.now().minusDays(1));
        saveNotification(NotificationType.UPDATE, "Meena reported 40 m dyed", "Cotton saree batch", meena, LocalDateTime.now().minusMinutes(1));
    }

    private void seedDemoInvoices() {
        List<ProductionOrder> orders = orderRepo.findAllByOrderByDueDateAsc();
        if (orders.isEmpty()) return;

        UserAccount retailer = userRepo.findByRoleOrderByNameAsc(UserRole.RETAILER).stream().findFirst().orElse(null);
        LocalDate today = LocalDate.now();
        int year = today.getYear();

        ProductionOrder kurta = orders.stream().filter(o -> o.getName().toLowerCase().contains("kurta")).findFirst().orElse(orders.get(0));
        ProductionOrder cotton = orders.stream().filter(o -> o.getName().toLowerCase().contains("cotton")).findFirst().orElse(orders.get(0));
        ProductionOrder silk = orders.stream().filter(o -> o.getName().toLowerCase().contains("silk")).findFirst().orElse(orders.get(0));

        saveInvoice("INV-" + year + "-001", kurta, retailer,
                "Anand Handloom Emporium", "98XXX 66666",
                200, "240.00", "5.00", "1000.00",
                today.minusDays(12), today.minusDays(2), today.minusDays(3),
                "Bank Transfer", "Settled in full on delivery", InvoiceStatus.PAID);

        saveInvoice("INV-" + year + "-002", cotton, retailer,
                "Anand Handloom Emporium", "98XXX 66666",
                100, "320.00", "5.00", "0.00",
                today.minusDays(1), today.plusDays(14), null,
                "UPI", "50% advance expected after dyeing", InvoiceStatus.ISSUED);

        saveInvoice("INV-" + year + "-003", silk, null,
                "Kaveri Silk House", "98XXX 77889",
                60, "650.00", "12.00", "500.00",
                today.minusDays(18), today.minusDays(4), null,
                "Cheque", "Follow up pending with buyer", InvoiceStatus.ISSUED);
    }

    private void saveInvoice(
            String number, ProductionOrder order, UserAccount customerUser,
            String customerName, String contact, int qty, String rate, String gst, String discount,
            LocalDate issueDate, LocalDate dueDate, LocalDate paidDate,
            String method, String notes, InvoiceStatus status) {
        if (invoiceRepo.existsByInvoiceNumberIgnoreCase(number)) return;
        BillingInvoice inv = new BillingInvoice();
        inv.setInvoiceNumber(number);
        inv.setOrder(order);
        inv.setOrderNameSnapshot(order != null ? order.getName() : "Textile batch");
        inv.setCustomerUser(customerUser);
        inv.setCustomerName(customerName);
        inv.setCustomerContact(contact);
        inv.setQuantityMeters(qty);
        inv.setRatePerMeter(new BigDecimal(rate));
        inv.setGstPercent(new BigDecimal(gst));
        inv.setDiscountAmount(new BigDecimal(discount));
        inv.setIssueDate(issueDate);
        inv.setDueDate(dueDate);
        inv.setPaidDate(paidDate);
        inv.setPaymentMethod(method);
        inv.setNotes(notes);
        inv.setStatus(status);
        inv.recalculateTotals();
        invoiceRepo.save(inv);
    }

    private UserAccount saveUser(String name, String email, String phone, UserRole role, EmployeeStatus status, String hash) {
        UserAccount u = new UserAccount();
        u.setName(name);
        u.setEmail(email);
        u.setPhone(phone);
        u.setRole(role);
        u.setStatus(status);
        u.setPasswordHash(hash);
        return userRepo.save(u);
    }

    private ProductionOrder saveOrder(String name, String desc, int qty, LocalDate due, int pct, OrderStatus status) {
        ProductionOrder o = new ProductionOrder();
        o.setName(name);
        o.setDescription(desc);
        o.setQuantityMeters(qty);
        o.setDueDate(due);
        o.setProgressPercent(pct);
        o.setStatus(status);
        return orderRepo.save(o);
    }

    private void saveTask(ProductionOrder order, UserAccount assignee, ProductionStage stage, int target, int completed, LocalDate due, LocalDate completedDate, TaskStatus status) {
        ProductionTask t = new ProductionTask();
        t.setOrder(order);
        t.setAssignee(assignee);
        t.setStage(stage);
        t.setStageOrder(stage.getStepOrder());
        t.setTargetMeters(target);
        t.setCompletedMeters(completed);
        t.setDueDate(due);
        t.setCompletedDate(completedDate);
        t.setStartedAt(completed > 0 ? LocalDateTime.now().minusDays(3) : null);
        t.setStatus(status);
        taskRepo.save(t);
    }

    private void saveMaterial(String name, ProductionStage stage, String unit, int received, int used, int needed) {
        MaterialItem m = new MaterialItem();
        m.setName(name);
        m.setStage(stage);
        m.setUnit(unit);
        m.setReceivedQty(received);
        m.setUsedQty(used);
        m.setNeededQty(needed);
        materialRepo.save(m);
    }

    private void seedMonthLogs(ProductionStage stage, UserAccount emp, List<Integer> values) {
        List<String> labels = List.of("Jan", "Feb", "Mar", "Apr", "May", "Jun");
        int year = LocalDate.now().getYear();
        for (int i = 0; i < values.size(); i++) {
            StageOutputLog log = new StageOutputLog();
            log.setStage(stage);
            log.setEmployee(emp);
            log.setMonthIndex(i + 1);
            log.setMonthLabel(labels.get(i));
            log.setYearValue(year);
            log.setOutputMeters(values.get(i));
            log.setRecordedDate(LocalDate.of(year, i + 1, 15));
            outputLogRepo.save(log);
        }
    }

    private ChatThread saveThread(String title, String subtitle, boolean group, String preview, LocalDateTime at) {
        ChatThread t = new ChatThread();
        t.setTitle(title);
        t.setSubtitle(subtitle);
        t.setGroupThread(group);
        t.setLastMessagePreview(preview);
        t.setLastMessageAt(at);
        return chatThreadRepo.save(t);
    }

    private void saveMessage(ChatThread thread, UserAccount sender, String content, LocalDateTime at) {
        ChatMessage m = new ChatMessage();
        m.setThread(thread);
        m.setSender(sender);
        m.setSenderNameSnapshot(sender.getName());
        m.setContent(content);
        m.setSentAt(at);
        chatMessageRepo.save(m);
    }

    private void saveNotification(NotificationType type, String msg, String subtext, UserAccount actor, LocalDateTime at) {
        AppNotification n = new AppNotification();
        n.setType(type);
        n.setBadgeLabel(type.getLabel());
        n.setMessage(msg);
        n.setSubtext(subtext);
        n.setActor(actor);
        n.setActorNameSnapshot(actor != null ? actor.getName() : "System");
        n.setCreatedAt(at);
        notificationRepo.save(n);
    }
}
