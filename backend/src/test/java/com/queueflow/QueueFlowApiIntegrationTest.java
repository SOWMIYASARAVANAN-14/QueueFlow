package com.queueflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.queueflow.dto.CreateAppointmentRequest;
import com.queueflow.dto.LoginRequest;
import com.queueflow.dto.RegisterRequest;
import com.queueflow.entity.*;
import com.queueflow.repository.AvailabilityRepository;
import com.queueflow.repository.RoleRepository;
import com.queueflow.repository.ServiceOfferingRepository;
import com.queueflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class QueueFlowApiIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private RoleRepository roles;
    @Autowired private UserRepository users;
    @Autowired private ServiceOfferingRepository services;
    @Autowired private AvailabilityRepository availabilities;
    @Autowired private PasswordEncoder encoder;

    private ServiceOffering seededService;
    private String staffToken;

    @BeforeEach
    void setupData() throws Exception {
        if (roles.findByName("CUSTOMER").isEmpty()) {
            for (String r : new String[]{"ADMIN", "STAFF", "CUSTOMER"}) {
                RoleEntity re = new RoleEntity();
                re.setName(r);
                re.setDescription(r + " role");
                roles.save(re);
            }
        }
        seededService = services.findByNameIgnoreCase("General Consultation").orElseGet(() -> {
            ServiceOffering s = new ServiceOffering();
            s.setName("General Consultation");
            s.setCategory("Healthcare");
            s.setDescription("Outpatient consultation");
            s.setDurationMinutes(20);
            s.setMaxCapacityPerSlot(2);
            s.setFeeAmount(BigDecimal.ZERO);
            s.setActive(true);
            s = services.save(s);
            for (DayOfWeek day : DayOfWeek.values()) {
                Availability a = new Availability();
                a.setService(s);
                a.setDayOfWeek(day);
                a.setStartTime(LocalTime.of(9, 0));
                a.setEndTime(LocalTime.of(17, 0));
                a.setSlotDurationMinutes(30);
                a.setMaxBookingsPerSlot(2);
                a.setActive(true);
                availabilities.save(a);
            }
            return s;
        });

        if (!users.existsByEmailIgnoreCase("staff@queueflow.test")) {
            User staff = new User();
            staff.setFullName("Staff Member");
            staff.setEmail("staff@queueflow.test");
            staff.setPasswordHash(encoder.encode("StaffPass123!"));
            staff.setRole(Role.STAFF);
            staff.setActive(true);
            users.save(staff);
        }
        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(new LoginRequest("staff@queueflow.test", "StaffPass123!"))))
            .andExpect(status().isOk())
            .andReturn();
        staffToken = mapper.readTree(loginRes.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void healthAndPublicServicesAccessibleWithoutAuth() throws Exception {
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/api/services"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value("General Consultation"));
    }

    @Test
    void endToEndBookingDoubleBookingPreventionAndQueueFlow() throws Exception {
        String email = "customer_" + System.nanoTime() + "@queueflow.test";
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(new RegisterRequest("Kavya Menon", email, "StrongPass123!", "9998887776"))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.role").value("CUSTOMER"))
            .andReturn();

        String customerToken = mapper.readTree(reg.getResponse().getContentAsString()).get("token").asText();

        // Customer cannot access admin users endpoint
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isForbidden());

        // Book an appointment for tomorrow at 10:00
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        CreateAppointmentRequest bookReq = new CreateAppointmentRequest(
            null, null, null, seededService.getId(), null, tomorrow, LocalTime.of(10, 0), "Integration test", null
        );
        MvcResult booked = mockMvc.perform(post("/api/appointments")
                .header("Authorization", "Bearer " + customerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(bookReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("WAITING"))
            .andExpect(jsonPath("$.queueNumber").isNumber())
            .andReturn();

        long appointmentId = mapper.readTree(booked.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate booking for same slot returns 409 CONFLICT
        mockMvc.perform(post("/api/appointments")
                .header("Authorization", "Bearer " + customerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(bookReq)))
            .andExpect(status().isConflict());

        // Staff starts serving -> completes appointment
        mockMvc.perform(post("/api/queue/appointments/" + appointmentId + "/start")
                .header("Authorization", "Bearer " + staffToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SERVING"));

        mockMvc.perform(post("/api/queue/appointments/" + appointmentId + "/complete")
                .header("Authorization", "Bearer " + staffToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("COMPLETED"));

        // Dashboard reflects real completed appointment
        mockMvc.perform(get("/api/dashboard").param("date", tomorrow.toString())
                .header("Authorization", "Bearer " + staffToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.completed").isNumber());
    }

    @Test
    void unauthenticatedAccessToProtectedRouteReturns401() throws Exception {
        mockMvc.perform(get("/api/appointments/mine"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401));
    }
}
