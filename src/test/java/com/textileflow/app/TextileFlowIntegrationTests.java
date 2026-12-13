package com.textileflow.app;

import com.textileflow.app.domain.ProductionTask;
import com.textileflow.app.domain.UserAccount;
import com.textileflow.app.repository.ProductionTaskRepository;
import com.textileflow.app.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class TextileFlowIntegrationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ProductionTaskRepository taskRepo;

    @Autowired
    private UserAccountRepository userRepo;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private MockHttpSession loginAs(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) res.getRequest().getSession(false);
    }

    @Test
    void seededAuthAndRoleChecksWork() throws Exception {
        mockMvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());

        MockHttpSession worker = loginAs("meena@example.com", "password123");
        mockMvc.perform(get("/api/my-tasks").session(worker))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
        mockMvc.perform(get("/api/employees/brief").session(worker))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/employees").session(worker))
                .andExpect(status().isForbidden());

        MockHttpSession admin = loginAs("admin@example.com", "password123");
        mockMvc.perform(get("/api/employees").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))));
    }

    @Test
    void dashboardOrdersMaterialsStatsCalendarWork() throws Exception {
        MockHttpSession admin = loginAs("admin@example.com", "password123");

        mockMvc.perform(get("/api/dashboard?period=MONTHLY").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeOrders", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.outputByStage", hasSize(3)));

        mockMvc.perform(get("/api/statistics?range=MONTHLY").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outputAgainstTarget", hasSize(4)))
                .andExpect(jsonPath("$.workloadPerPerson", not(empty())));

        mockMvc.perform(get("/api/materials").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(4))));

        LocalDate now = LocalDate.now();
        mockMvc.perform(get("/api/calendar?year=" + now.getYear() + "&month=" + now.getMonthValue()).session(admin))
                .andExpect(status().isOk());
    }

    @Test
    void workerCanUpdateProgressAndCreateAndDeleteOrderSafely() throws Exception {
        MockHttpSession meena = loginAs("meena@example.com", "password123");
        ProductionTask meenaTask = taskRepo.findAllWithOrderAndAssignee().stream()
                .filter(t -> t.getAssignee() != null && "meena@example.com".equals(t.getAssignee().getEmail()))
                .findFirst().orElseThrow();

        mockMvc.perform(put("/api/my-tasks/" + meenaTask.getId() + "/progress")
                        .session(meena)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completedMeters\":50,\"markDone\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedMeters").value(50));

        MockHttpSession admin = loginAs("admin@example.com", "password123");
        LocalDate due = LocalDate.now().plusDays(25);
        MvcResult createRes = mockMvc.perform(post("/api/orders")
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Disposable Test Batch\",\"description\":\"50 m\",\"quantityMeters\":50,\"dueDate\":\"" + due + "\",\"createDefaultStages\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stages", hasSize(5)))
                .andReturn();

        String body = createRes.getResponse().getContentAsString();
        var m = java.util.regex.Pattern.compile("\"id\":(\\d+)").matcher(body);
        assertTrue(m.find());
        String idStr = m.group(1);
        mockMvc.perform(delete("/api/orders/" + idStr).session(admin))
                .andExpect(status().isOk());
    }

    @Test
    void employeeWithTasksCanBeDeletedSafelyWithoutFkViolation() throws Exception {
        MockHttpSession admin = loginAs("admin@example.com", "password123");

        MvcResult empRes = mockMvc.perform(post("/api/employees")
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Temp Weaver\",\"email\":\"tempweaver@example.com\",\"phone\":\"99999 00000\",\"role\":\"WEAVER\"}"))
                .andExpect(status().isOk())
                .andReturn();
        UserAccount temp = userRepo.findByEmailIgnoreCase("tempweaver@example.com").orElseThrow();

        Long firstOrderId = taskRepo.findAllWithOrderAndAssignee().get(0).getOrder().getId();
        mockMvc.perform(post("/api/tasks")
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":" + firstOrderId + ",\"assigneeId\":" + temp.getId() + ",\"stage\":\"WEAVING\",\"targetMeters\":20,\"dueDate\":\"" + LocalDate.now().plusDays(5) + "\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/employees/" + temp.getId()).session(admin))
                .andExpect(status().isOk());
        assertTrue(userRepo.findById(temp.getId()).isEmpty());
    }
}
