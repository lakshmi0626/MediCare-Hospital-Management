package com.medicare;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicare.dto.ClinicalDtos.PatientDto;
import com.medicare.dto.ClinicalDtos.PatientRequest;
import com.medicare.dto.OperationsDtos.InvoiceItemRequest;
import com.medicare.dto.OperationsDtos.InvoiceRequest;
import com.medicare.exception.BadRequestException;
import com.medicare.service.BillingService;
import com.medicare.service.DashboardReportService;
import com.medicare.service.PatientService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DashboardReportExportTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DashboardReportService reportService;

    @Autowired
    private PatientService patientService;

    @Autowired
    private BillingService billingService;

    private String loginAdmin() throws Exception {
        String payload = objectMapper.writeValueAsString(Map.of("username", "admin", "password", "Admin@123"));
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        return node.get("token").asText();
    }

    @Test
    void analyticsRejectsInvertedDateRange() {
        LocalDate start = LocalDate.now();
        LocalDate end = LocalDate.now().minusDays(5);

        assertThatThrownBy(() -> reportService.getAnalyticsReport(start, end))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Start date");
    }

    @Test
    void reportExportRejectsUnsupportedTypeAndNeutralizesCsvFormulas() throws Exception {
        String adminToken = loginAdmin();

        // Unsupported export type -> 400
        mockMvc.perform(get("/api/reports/export/csv")
                        .param("type", "../../secret")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // Valid export returns sanitized Content-Disposition header
        mockMvc.perform(get("/api/reports/export/csv")
                        .param("type", "DEPARTMENTS")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"medicare-report-departments.csv\""));

        // Formula-prefixed patient name is neutralized in CSV output
        PatientDto formulaPatient = patientService.createPatient(new PatientRequest(
                "=CMD|' /C calc'!A0", LocalDate.of(1995, 4, 12), "Other", "9999900000",
                "formula@medicare.example", null, null, null, "O+", null, null));
        billingService.createInvoice(new InvoiceRequest(
                formulaPatient.id(), null, null, BigDecimal.ZERO, BigDecimal.ZERO, "Test",
                List.of(new InvoiceItemRequest("CONSULTATION", "Visit", 1, new BigDecimal("250.00")))), null);

        String csv = reportService.exportCsvReport("pending-payments", LocalDate.now().minusDays(7), LocalDate.now());
        assertThat(csv).contains("\"'=CMD|' /C calc'!A0\"");
    }
}
