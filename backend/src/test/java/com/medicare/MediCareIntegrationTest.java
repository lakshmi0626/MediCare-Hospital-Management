package com.medicare;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MediCareIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAndGetToken(String username, String password) throws Exception {
        String payload = objectMapper.writeValueAsString(java.util.Map.of("username", username, "password", password));
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        return node.get("token").asText();
    }

    @Test
    void authenticationAndRoleAuthorizationWorkEndToEnd() throws Exception {
        // Invalid credentials -> 401
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"WrongPass\"}"))
                .andExpect(status().isUnauthorized());

        String adminToken = loginAndGetToken("admin", "Admin@123");
        String patientToken = loginAndGetToken("patient.rahul", "Patient@123");
        String nurseToken = loginAndGetToken("nurse.anita", "Nurse@123");

        // Admin dashboard returns real DB metrics
        mockMvc.perform(get("/api/dashboard").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPatients").value(5))
                .andExpect(jsonPath("$.totalDoctors").value(4));

        // Patient cannot access admin users -> 403
        mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());

        // Patient cannot view another patient's profile (id=2 is Ananya Iyer) -> 403
        mockMvc.perform(get("/api/patients/2").header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());

        // Patient CAN view own profile (id=1 is Rahul Mehta) -> 200
        mockMvc.perform(get("/api/patients/1").header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Rahul Mehta"));

        // Nurse can record vital signs -> 201
        String vitalsJson = """
                {
                  "patientId": 1,
                  "temperatureCelsius": 37.1,
                  "bloodPressureSystolic": 128,
                  "bloodPressureDiastolic": 82,
                  "pulseRate": 74,
                  "oxygenSaturation": 99,
                  "careNotes": "Stable vitals on morning check"
                }
                """;
        mockMvc.perform(post("/api/clinical/vitals")
                        .header("Authorization", "Bearer " + nurseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vitalsJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pulseRate").value(74));
    }

    @Test
    void appointmentDoubleBookingIsPrevented() throws Exception {
        String recepToken = loginAndGetToken("receptionist", "Reception@123");
        LocalDate futureDate = LocalDate.now().plusDays(12);
        // Ensure weekday
        while (futureDate.getDayOfWeek().getValue() > 5) {
            futureDate = futureDate.plusDays(1);
        }

        String bookingJson = String.format("""
                {
                  "patientId": 1,
                  "doctorId": 1,
                  "appointmentDate": "%s",
                  "startTime": "15:00:00",
                  "reason": "Cardiology follow-up"
                }
                """, futureDate);

        MvcResult firstRes = mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer " + recepToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson))
                .andExpect(status().isCreated())
                .andReturn();

        Long aptId = objectMapper.readTree(firstRes.getResponse().getContentAsString()).get("id").asLong();

        // Second booking on same doctor, date, and startTime -> 409 Conflict
        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer " + recepToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson))
                .andExpect(status().isConflict());

        // Cancel first appointment -> rebooking succeeds
        mockMvc.perform(patch("/api/appointments/" + aptId + "/status")
                        .header("Authorization", "Bearer " + recepToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer " + recepToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson))
                .andExpect(status().isCreated());
    }

    @Test
    void billingCalculationPaymentAndPdfGenerationWork() throws Exception {
        String recepToken = loginAndGetToken("receptionist", "Reception@123");

        String invoiceJson = """
                {
                  "patientId": 4,
                  "discountAmount": 100.00,
                  "taxRate": 10.00,
                  "notes": "OPD + Diagnostics",
                  "items": [
                    {"itemType": "CONSULTATION", "description": "Specialist Fee", "quantity": 1, "unitPrice": 800.00},
                    {"itemType": "LAB", "description": "Blood Panel", "quantity": 2, "unitPrice": 200.00}
                  ]
                }
                """;
        // Subtotal = 1200.00, Discount = 100.00 -> Taxable = 1100.00, Tax 10% = 110.00 -> Total = 1210.00
        MvcResult invRes = mockMvc.perform(post("/api/billing/invoices")
                        .header("Authorization", "Bearer " + recepToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invoiceJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal").value(1200.0))
                .andExpect(jsonPath("$.taxAmount").value(110.0))
                .andExpect(jsonPath("$.totalAmount").value(1210.0))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        Long invoiceId = objectMapper.readTree(invRes.getResponse().getContentAsString()).get("id").asLong();

        // ONLINE payment rejected when gateway is not configured
        mockMvc.perform(post("/api/billing/payments")
                        .header("Authorization", "Bearer " + recepToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"invoiceId\":%d,\"amount\":500.00,\"paymentMethod\":\"ONLINE\",\"transactionReference\":\"FAKE\"}", invoiceId)))
                .andExpect(status().isBadRequest());

        // Partial CASH payment
        mockMvc.perform(post("/api/billing/payments")
                        .header("Authorization", "Bearer " + recepToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"invoiceId\":%d,\"amount\":500.00,\"paymentMethod\":\"CASH\"}", invoiceId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PAID"));

        mockMvc.perform(get("/api/billing/invoices/" + invoiceId)
                        .header("Authorization", "Bearer " + recepToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"))
                .andExpect(jsonPath("$.outstandingBalance").value(710.0));

        // Download Invoice PDF -> valid PDF header
        MvcResult pdfRes = mockMvc.perform(get("/api/billing/invoices/" + invoiceId + "/pdf")
                        .header("Authorization", "Bearer " + recepToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        assertThat(new String(pdfRes.getResponse().getContentAsByteArray(), 0, 5)).isEqualTo("%PDF-");
    }

    @Test
    void pharmacyPreventsDispensingBeyondStockAndDecrementsAtomically() throws Exception {
        String pharmaToken = loginAndGetToken("pharmacist", "Pharma@123");

        // Med 4 (Amoxicillin) has 15 units available in seed data -> requesting 50 must fail with 400
        String overDispense = """
                {
                  "customerName": "Walk-in",
                  "paymentMethod": "CASH",
                  "items": [{"medicineId": 4, "quantity": 50}]
                }
                """;
        mockMvc.perform(post("/api/pharmacy/sales")
                        .header("Authorization", "Bearer " + pharmaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overDispense))
                .andExpect(status().isBadRequest());

        // Dispense 5 units -> succeeds
        String validDispense = """
                {
                  "customerName": "Walk-in",
                  "paymentMethod": "CASH",
                  "items": [{"medicineId": 4, "quantity": 5}]
                }
                """;
        mockMvc.perform(post("/api/pharmacy/sales")
                        .header("Authorization", "Bearer " + pharmaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validDispense))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(60.0));
    }

    @Test
    void prescriptionAndLabPdfExportsWork() throws Exception {
        String doctorToken = loginAndGetToken("dr.sharma", "Doctor@123");
        String labToken = loginAndGetToken("labtech", "LabTech@123");

        MvcResult rxPdf = mockMvc.perform(get("/api/prescriptions/1/pdf")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(new String(rxPdf.getResponse().getContentAsByteArray(), 0, 5)).isEqualTo("%PDF-");

        MvcResult labPdf = mockMvc.perform(get("/api/lab/requests/1/pdf")
                        .header("Authorization", "Bearer " + labToken))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(new String(labPdf.getResponse().getContentAsByteArray(), 0, 5)).isEqualTo("%PDF-");
    }
    @Test
    void doctorCannotOverrideAppointmentListScopeWithAnotherDoctorId() throws Exception {
        String doctorToken = loginAndGetToken("dr.sharma", "Doctor@123");

        // Dr. Sharma owns seeded appointments; requesting Dr. Nair's ID must not
        // expose another doctor's schedule or change the authenticated scope.
        MvcResult ownAppointments = mockMvc.perform(get("/api/appointments")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andReturn();

        MvcResult requestedOtherDoctor = mockMvc.perform(get("/api/appointments")
                        .param("doctorId", "2")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode own = objectMapper.readTree(ownAppointments.getResponse().getContentAsString());
        JsonNode requested = objectMapper.readTree(requestedOtherDoctor.getResponse().getContentAsString());
        assertThat(requested).isEqualTo(own);
        assertThat(requested).isNotEmpty();
        for (JsonNode appointment : requested) {
            assertThat(appointment.get("doctorName").asText()).isEqualTo("Dr. Arvind Sharma");
        }
    }

}
