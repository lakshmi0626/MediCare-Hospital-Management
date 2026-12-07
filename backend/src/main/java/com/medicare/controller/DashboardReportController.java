package com.medicare.controller;

import com.medicare.dto.OperationsDtos.NotificationDto;
import com.medicare.exception.BadRequestException;
import com.medicare.security.UserPrincipal;
import com.medicare.service.DashboardReportService;
import com.medicare.service.NotificationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api")
public class DashboardReportController {
    private static final Set<String> ALLOWED_REPORT_TYPES = Set.of(
            "departments", "doctors", "stock", "pending-payments"
    );

    private final DashboardReportService dashboardReportService;
    private final NotificationService notificationService;

    public DashboardReportController(
            DashboardReportService dashboardReportService,
            NotificationService notificationService) {
        this.dashboardReportService = dashboardReportService;
        this.notificationService = notificationService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboard(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(dashboardReportService.getRoleDashboard(principal));
    }

    @GetMapping("/reports/analytics")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'PHARMACIST', 'LAB_TECH', 'DOCTOR')")
    public ResponseEntity<Map<String, Object>> getAnalytics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(dashboardReportService.getAnalyticsReport(startDate, endDate));
    }

    @GetMapping("/reports/export/csv")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'PHARMACIST', 'LAB_TECH', 'DOCTOR')")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(defaultValue = "departments") String type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        String safeType = normalizeReportType(type);
        String csv = dashboardReportService.exportCsvReport(safeType, startDate, endDate);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"medicare-report-" + safeType + ".csv\"")
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/reports/export/pdf")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'PHARMACIST', 'LAB_TECH', 'DOCTOR')")
    public ResponseEntity<byte[]> exportPdf(
            @RequestParam(defaultValue = "departments") String type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        String safeType = normalizeReportType(type);
        byte[] pdf = dashboardReportService.exportPdfReport(safeType, startDate, endDate);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"medicare-report-" + safeType + ".pdf\"")
                .body(pdf);
    }

    private String normalizeReportType(String type) {
        String normalized = type == null ? "departments" : type.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_REPORT_TYPES.contains(normalized)) {
            throw new BadRequestException("Unsupported report type: " + type);
        }
        return normalized;
    }

    @GetMapping("/notifications")
    public ResponseEntity<Map<String, Object>> getNotifications(@AuthenticationPrincipal UserPrincipal principal) {
        List<NotificationDto> items = notificationService.getUserNotifications(principal.getId());
        long unread = notificationService.getUnreadCount(principal.getId());
        return ResponseEntity.ok(Map.of("items", items, "unreadCount", unread));
    }

    @PatchMapping("/notifications/{id}/read")
    public ResponseEntity<Void> markRead(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        notificationService.markAsRead(id, principal.getId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/notifications/read-all")
    public ResponseEntity<Void> markAllRead(@AuthenticationPrincipal UserPrincipal principal) {
        notificationService.markAllAsRead(principal.getId());
        return ResponseEntity.noContent().build();
    }
}
