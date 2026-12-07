package com.medicare.service;

import com.medicare.entity.*;
import com.medicare.exception.BadRequestException;
import com.medicare.repository.*;
import com.medicare.security.UserPrincipal;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardReportService {
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final StaffRepository staffRepository;
    private final DepartmentRepository departmentRepository;
    private final AppointmentRepository appointmentRepository;
    private final InvoiceRepository invoiceRepository;
    private final PharmacySaleRepository pharmacySaleRepository;
    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository batchRepository;
    private final LabTestRepository labTestRepository;
    private final AdmissionRepository admissionRepository;
    private final AuditLogRepository auditLogRepository;
    private final AppointmentService appointmentService;
    private final HospitalSetupService hospitalSetupService;
    private final PdfService pdfService;

    public DashboardReportService(
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            StaffRepository staffRepository,
            DepartmentRepository departmentRepository,
            AppointmentRepository appointmentRepository,
            InvoiceRepository invoiceRepository,
            PharmacySaleRepository pharmacySaleRepository,
            MedicineRepository medicineRepository,
            MedicineBatchRepository batchRepository,
            LabTestRepository labTestRepository,
            AdmissionRepository admissionRepository,
            AuditLogRepository auditLogRepository,
            AppointmentService appointmentService,
            HospitalSetupService hospitalSetupService,
            PdfService pdfService) {
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.staffRepository = staffRepository;
        this.departmentRepository = departmentRepository;
        this.appointmentRepository = appointmentRepository;
        this.invoiceRepository = invoiceRepository;
        this.pharmacySaleRepository = pharmacySaleRepository;
        this.medicineRepository = medicineRepository;
        this.batchRepository = batchRepository;
        this.labTestRepository = labTestRepository;
        this.admissionRepository = admissionRepository;
        this.auditLogRepository = auditLogRepository;
        this.appointmentService = appointmentService;
        this.hospitalSetupService = hospitalSetupService;
        this.pdfService = pdfService;
    }

    public Map<String, Object> getAdminDashboard() {
        LocalDate today = LocalDate.now();
        long totalPatients = patientRepository.count();
        long totalDoctors = doctorRepository.count();
        long totalStaff = staffRepository.count();
        long todayAppointments = appointmentRepository.countByAppointmentDate(today);
        long pendingAppointments = appointmentRepository.countByStatusIn(
                List.of(AppointmentStatus.SCHEDULED, AppointmentStatus.CONFIRMED, AppointmentStatus.CHECKED_IN));
        long completedAppointments = appointmentRepository.countByStatus(AppointmentStatus.COMPLETED);
        BigDecimal totalRevenue = invoiceRepository.sumTotalPaidRevenue();
        BigDecimal pendingPayments = invoiceRepository.sumPendingBalances();

        List<Department> departments = departmentRepository.findAll();
        List<Appointment> allAppointments = appointmentRepository.findAll();
        List<Doctor> allDoctors = doctorRepository.findAll();

        List<Map<String, Object>> departmentStats = departments.stream().map(d -> {
            long docCount = allDoctors.stream().filter(doc -> doc.getDepartment().getId().equals(d.getId())).count();
            long aptCount = allAppointments.stream().filter(a -> a.getDepartment().getId().equals(d.getId())).count();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("department", d.getName());
            row.put("code", d.getCode());
            row.put("doctors", docCount);
            row.put("appointments", aptCount);
            return row;
        }).toList();

        List<Invoice> allInvoices = invoiceRepository.findAll();
        List<Patient> allPatients = patientRepository.findAll();
        List<Map<String, Object>> monthlyRevenueChart = new ArrayList<>();
        List<Map<String, Object>> patientRegistrationChart = new ArrayList<>();

        YearMonth currentMonth = YearMonth.from(today);
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = currentMonth.minusMonths(i);
            String label = ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + ym.getYear();
            BigDecimal rev = allInvoices.stream()
                    .filter(inv -> inv.getIssueDate() != null && YearMonth.from(inv.getIssueDate()).equals(ym))
                    .map(Invoice::getPaidAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal billed = allInvoices.stream()
                    .filter(inv -> inv.getIssueDate() != null && YearMonth.from(inv.getIssueDate()).equals(ym))
                    .map(Invoice::getTotalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            long regs = allPatients.stream()
                    .filter(p -> p.getRegistrationDate() != null && YearMonth.from(p.getRegistrationDate()).equals(ym))
                    .count();

            monthlyRevenueChart.add(Map.of("month", label, "revenue", rev, "billed", billed));
            patientRegistrationChart.add(Map.of("month", label, "registrations", regs));
        }

        var recentAppointments = allAppointments.stream()
                .sorted(Comparator.comparing(Appointment::getAppointmentDate).reversed()
                        .thenComparing(Appointment::getStartTime))
                .limit(8)
                .map(appointmentService::toDto)
                .toList();

        var recentActivities = auditLogRepository.findTop15ByOrderByCreatedAtDesc();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalPatients", totalPatients);
        result.put("totalDoctors", totalDoctors);
        result.put("totalStaff", totalStaff);
        result.put("todayAppointments", todayAppointments);
        result.put("pendingAppointments", pendingAppointments);
        result.put("completedAppointments", completedAppointments);
        result.put("totalRevenue", totalRevenue);
        result.put("pendingPayments", pendingPayments);
        result.put("departmentStats", departmentStats);
        result.put("monthlyRevenueChart", monthlyRevenueChart);
        result.put("patientRegistrationChart", patientRegistrationChart);
        result.put("recentAppointments", recentAppointments);
        result.put("recentActivities", recentActivities);
        return result;
    }

    public Map<String, Object> getRoleDashboard(UserPrincipal principal) {
        LocalDate today = LocalDate.now();
        return switch (principal.getRoleName()) {
            case ADMIN -> getAdminDashboard();
            case DOCTOR -> {
                Doctor doc = doctorRepository.findByUserId(principal.getId()).orElse(null);
                List<Appointment> docApts = doc != null
                        ? appointmentRepository.findByDoctorIdOrderByAppointmentDateDescStartTimeDesc(doc.getId())
                        : List.of();
                long todayCount = docApts.stream().filter(a -> a.getAppointmentDate().equals(today)).count();
                long completedCount = docApts.stream().filter(a -> a.getStatus() == AppointmentStatus.COMPLETED).count();
                long uniquePatients = docApts.stream().map(a -> a.getPatient().getId()).distinct().count();
                yield Map.of(
                        "doctorName", doc != null ? doc.getFullName() : principal.getFullName(),
                        "todayAppointments", todayCount,
                        "totalAssignedPatients", uniquePatients,
                        "completedConsultations", completedCount,
                        "pendingConsultations", docApts.stream().filter(a -> a.getStatus() == AppointmentStatus.SCHEDULED || a.getStatus() == AppointmentStatus.CONFIRMED || a.getStatus() == AppointmentStatus.CHECKED_IN).count(),
                        "upcomingAppointments", docApts.stream().limit(8).map(appointmentService::toDto).toList()
                );
            }
            case RECEPTIONIST -> Map.of(
                    "totalPatients", patientRepository.count(),
                    "todayRegistrations", patientRepository.countByRegistrationDate(today),
                    "todayAppointments", appointmentRepository.countByAppointmentDate(today),
                    "pendingPayments", invoiceRepository.sumPendingBalances(),
                    "recentAppointments", appointmentRepository.findByAppointmentDateOrderByStartTimeAsc(today)
                            .stream().map(appointmentService::toDto).toList()
            );
            case NURSE -> Map.of(
                    "activeAdmissions", admissionRepository.findByStatusOrderByAdmissionDateDesc("ADMITTED").size(),
                    "checkedInPatients", appointmentRepository.countByStatus(AppointmentStatus.CHECKED_IN),
                    "todayAppointments", appointmentRepository.countByAppointmentDate(today),
                    "admissions", admissionRepository.findByStatusOrderByAdmissionDateDesc("ADMITTED")
            );
            case PHARMACIST -> {
                long lowStockCount = medicineRepository.findAll().stream()
                        .filter(m -> batchRepository.sumAvailableStock(m.getId(), today) <= m.getReorderLevel())
                        .count();
                long expiringCount = batchRepository.findExpiringSoon(today.plusDays(60)).size();
                List<PharmacySale> sales = pharmacySaleRepository.findAllByOrderBySaleDateDesc();
                BigDecimal salesRevenue = sales.stream().map(PharmacySale::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
                yield Map.of(
                        "totalMedicines", medicineRepository.count(),
                        "lowStockCount", lowStockCount,
                        "expiringBatchesCount", expiringCount,
                        "totalSalesCount", sales.size(),
                        "totalPharmacyRevenue", salesRevenue
                );
            }
            case LAB_TECH -> Map.of(
                    "requestedCount", labTestRepository.countByStatus(LabTestStatus.REQUESTED),
                    "sampleCollectedCount", labTestRepository.countByStatus(LabTestStatus.SAMPLE_COLLECTED),
                    "processingCount", labTestRepository.countByStatus(LabTestStatus.PROCESSING),
                    "completedCount", labTestRepository.countByStatus(LabTestStatus.COMPLETED) + labTestRepository.countByStatus(LabTestStatus.DELIVERED)
            );
            case PATIENT -> {
                Patient p = patientRepository.findByUserId(principal.getId()).orElse(null);
                if (p == null) {
                    yield Map.of("appointmentsCount", 0, "outstandingBalance", BigDecimal.ZERO);
                }
                var apts = appointmentRepository.findByPatientIdOrderByAppointmentDateDescStartTimeDesc(p.getId());
                var invs = invoiceRepository.findByPatientIdOrderByIssueDateDescIdDesc(p.getId());
                BigDecimal outstanding = invs.stream().map(Invoice::getOutstandingBalance).reduce(BigDecimal.ZERO, BigDecimal::add);
                var labs = labTestRepository.findByPatientIdOrderByRequestedAtDesc(p.getId());
                yield Map.of(
                        "patientCode", p.getPatientCode(),
                        "appointmentsCount", apts.size(),
                        "upcomingAppointments", apts.stream().filter(a -> !a.getAppointmentDate().isBefore(today) && a.getStatus() != AppointmentStatus.CANCELLED).map(appointmentService::toDto).toList(),
                        "labReportsCount", labs.size(),
                        "outstandingBalance", outstanding
                );
            }
        };
    }

    public Map<String, Object> getAnalyticsReport(LocalDate startDate, LocalDate endDate) {
        LocalDate start = startDate != null ? startDate : LocalDate.now().minusDays(30);
        LocalDate end = endDate != null ? endDate : LocalDate.now();
        if (start.isAfter(end)) {
            throw new BadRequestException("Start date cannot be after end date");
        }

        List<Patient> patients = patientRepository.findByRegistrationDateBetween(start, end);
        List<Appointment> appointments = appointmentRepository.findByDateBetween(start, end);
        List<Invoice> invoices = invoiceRepository.findByIssueDateBetween(start, end);
        List<PharmacySale> sales = pharmacySaleRepository.findBySaleDateBetween(start.atStartOfDay(), end.plusDays(1).atStartOfDay());
        List<LabTest> labTests = labTestRepository.findAllByOrderByRequestedAtDesc().stream()
                .filter(l -> l.getRequestedAt() != null
                        && !l.getRequestedAt().toLocalDate().isBefore(start)
                        && !l.getRequestedAt().toLocalDate().isAfter(end))
                .toList();

        BigDecimal totalBilled = invoices.stream().map(Invoice::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCollected = invoices.stream().map(Invoice::getPaidAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalPending = invoices.stream().map(Invoice::getOutstandingBalance).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pharmacyRevenue = sales.stream().map(PharmacySale::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        // Daily patient registrations
        Map<LocalDate, Long> dailyRegMap = patients.stream()
                .collect(Collectors.groupingBy(Patient::getRegistrationDate, TreeMap::new, Collectors.counting()));
        List<Map<String, Object>> dailyRegistrations = dailyRegMap.entrySet().stream()
                .map(e -> Map.<String, Object>of("date", e.getKey().toString(), "count", e.getValue()))
                .toList();

        // Monthly registrations
        Map<YearMonth, Long> monthlyRegMap = patients.stream()
                .collect(Collectors.groupingBy(p -> YearMonth.from(p.getRegistrationDate()), TreeMap::new, Collectors.counting()));
        List<Map<String, Object>> monthlyRegistrations = monthlyRegMap.entrySet().stream()
                .map(e -> Map.<String, Object>of("month", e.getKey().toString(), "count", e.getValue()))
                .toList();

        // Doctor appointment statistics
        Map<String, List<Appointment>> byDoctor = appointments.stream()
                .collect(Collectors.groupingBy(a -> a.getDoctor().getFullName()));
        List<Map<String, Object>> doctorStats = byDoctor.entrySet().stream().map(e -> {
            long completed = e.getValue().stream().filter(a -> a.getStatus() == AppointmentStatus.COMPLETED).count();
            long cancelled = e.getValue().stream().filter(a -> a.getStatus() == AppointmentStatus.CANCELLED).count();
            return Map.<String, Object>of(
                    "doctorName", e.getKey(),
                    "totalAppointments", e.getValue().size(),
                    "completed", completed,
                    "cancelled", cancelled
            );
        }).toList();

        // Department performance
        Map<String, List<Appointment>> byDept = appointments.stream()
                .collect(Collectors.groupingBy(a -> a.getDepartment().getName()));
        List<Map<String, Object>> departmentPerformance = byDept.entrySet().stream().map(e -> {
            BigDecimal estFee = e.getValue().stream()
                    .filter(a -> a.getStatus() == AppointmentStatus.COMPLETED)
                    .map(a -> a.getDoctor().getConsultationFee())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return Map.<String, Object>of(
                    "department", e.getKey(),
                    "appointments", e.getValue().size(),
                    "consultationRevenue", estFee
            );
        }).toList();

        // Medicine stock summary
        List<Map<String, Object>> medicineStock = medicineRepository.findAll().stream().map(m -> {
            int qty = batchRepository.sumAvailableStock(m.getId(), LocalDate.now());
            return Map.<String, Object>of(
                    "medicineCode", m.getMedicineCode(),
                    "name", m.getName(),
                    "category", m.getCategory(),
                    "availableStock", qty,
                    "reorderLevel", m.getReorderLevel(),
                    "lowStock", qty <= m.getReorderLevel()
            );
        }).toList();

        // Pending payments list
        List<Map<String, Object>> pendingInvoices = invoiceRepository.findAllByOrderByIssueDateDescIdDesc().stream()
                .filter(i -> i.getOutstandingBalance().compareTo(BigDecimal.ZERO) > 0)
                .map(i -> Map.<String, Object>of(
                        "invoiceNumber", i.getInvoiceNumber(),
                        "patientName", i.getPatient().getFullName(),
                        "issueDate", i.getIssueDate().toString(),
                        "totalAmount", i.getTotalAmount(),
                        "outstandingBalance", i.getOutstandingBalance(),
                        "status", i.getStatus().name()
                )).toList();

        // Lab summary
        Map<String, Long> labByStatus = labTests.stream()
                .collect(Collectors.groupingBy(l -> l.getStatus().name(), Collectors.counting()));

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("startDate", start.toString());
        res.put("endDate", end.toString());
        res.put("summary", Map.of(
                "newPatients", patients.size(),
                "totalAppointments", appointments.size(),
                "totalBilled", totalBilled,
                "totalCollected", totalCollected,
                "totalPending", totalPending,
                "pharmacySalesCount", sales.size(),
                "pharmacyRevenue", pharmacyRevenue,
                "labTestsCount", labTests.size()
        ));
        res.put("dailyRegistrations", dailyRegistrations);
        res.put("monthlyRegistrations", monthlyRegistrations);
        res.put("doctorStats", doctorStats);
        res.put("departmentPerformance", departmentPerformance);
        res.put("medicineStock", medicineStock);
        res.put("pendingInvoices", pendingInvoices);
        res.put("labStatusSummary", labByStatus);
        return res;
    }

    public String exportCsvReport(String reportType, LocalDate startDate, LocalDate endDate) {
        Map<String, Object> report = getAnalyticsReport(startDate, endDate);
        StringBuilder sb = new StringBuilder();
        String normalizedType = reportType == null ? "departments" : reportType.trim().toLowerCase(Locale.ENGLISH);
        switch (normalizedType) {
            case "doctors" -> {
                sb.append("Doctor Name,Total Appointments,Completed,Cancelled\n");
                @SuppressWarnings("unchecked")
                var rows = (List<Map<String, Object>>) report.get("doctorStats");
                for (var r : rows) {
                    sb.append(csv(r.get("doctorName"))).append(',')
                      .append(r.get("totalAppointments")).append(',')
                      .append(r.get("completed")).append(',')
                      .append(r.get("cancelled")).append('\n');
                }
            }
            case "stock" -> {
                sb.append("Code,Medicine Name,Category,Available Stock,Reorder Level,Low Stock\n");
                @SuppressWarnings("unchecked")
                var rows = (List<Map<String, Object>>) report.get("medicineStock");
                for (var r : rows) {
                    sb.append(csv(r.get("medicineCode"))).append(',')
                      .append(csv(r.get("name"))).append(',')
                      .append(csv(r.get("category"))).append(',')
                      .append(r.get("availableStock")).append(',')
                      .append(r.get("reorderLevel")).append(',')
                      .append(r.get("lowStock")).append('\n');
                }
            }
            case "pending-payments" -> {
                sb.append("Invoice Number,Patient Name,Issue Date,Total Amount,Outstanding Balance,Status\n");
                @SuppressWarnings("unchecked")
                var rows = (List<Map<String, Object>>) report.get("pendingInvoices");
                for (var r : rows) {
                    sb.append(csv(r.get("invoiceNumber"))).append(',')
                      .append(csv(r.get("patientName"))).append(',')
                      .append(r.get("issueDate")).append(',')
                      .append(r.get("totalAmount")).append(',')
                      .append(r.get("outstandingBalance")).append(',')
                      .append(r.get("status")).append('\n');
                }
            }
            default -> {
                sb.append("Department,Appointments,Consultation Revenue\n");
                @SuppressWarnings("unchecked")
                var rows = (List<Map<String, Object>>) report.get("departmentPerformance");
                for (var r : rows) {
                    sb.append(csv(r.get("department"))).append(',')
                      .append(r.get("appointments")).append(',')
                      .append(r.get("consultationRevenue")).append('\n');
                }
            }
        }
        return sb.toString();
    }

    public byte[] exportPdfReport(String reportType, LocalDate startDate, LocalDate endDate) {
        Map<String, Object> report = getAnalyticsReport(startDate, endDate);
        HospitalSettings settings = hospitalSetupService.getSettings();
        @SuppressWarnings("unchecked")
        Map<String, Object> summary = (Map<String, Object>) report.get("summary");
        Map<String, String> summaryMetrics = new LinkedHashMap<>();
        summaryMetrics.put("New Patients", String.valueOf(summary.get("newPatients")));
        summaryMetrics.put("Appointments", String.valueOf(summary.get("totalAppointments")));
        summaryMetrics.put("Collected Revenue", settings.getCurrencySymbol() + " " + summary.get("totalCollected"));
        summaryMetrics.put("Pending Balances", settings.getCurrencySymbol() + " " + summary.get("totalPending"));

        List<String> headers;
        List<List<String>> rows = new ArrayList<>();
        String title;

        String normalizedType = reportType == null ? "departments" : reportType.trim().toLowerCase(Locale.ENGLISH);
        switch (normalizedType) {
            case "doctors" -> {
                title = "Doctor Appointment Statistics (" + report.get("startDate") + " to " + report.get("endDate") + ")";
                headers = List.of("Doctor Name", "Total Appointments", "Completed", "Cancelled");
                @SuppressWarnings("unchecked")
                var data = (List<Map<String, Object>>) report.get("doctorStats");
                for (var r : data) {
                    rows.add(List.of(String.valueOf(r.get("doctorName")), String.valueOf(r.get("totalAppointments")),
                            String.valueOf(r.get("completed")), String.valueOf(r.get("cancelled"))));
                }
            }
            case "stock" -> {
                title = "Pharmacy Medicine Stock Report";
                headers = List.of("Code", "Medicine", "Category", "Available", "Reorder Level", "Low Stock");
                @SuppressWarnings("unchecked")
                var data = (List<Map<String, Object>>) report.get("medicineStock");
                for (var r : data) {
                    rows.add(List.of(String.valueOf(r.get("medicineCode")), String.valueOf(r.get("name")),
                            String.valueOf(r.get("category")), String.valueOf(r.get("availableStock")),
                            String.valueOf(r.get("reorderLevel")), String.valueOf(r.get("lowStock"))));
                }
            }
            case "pending-payments" -> {
                title = "Pending Payments Report";
                headers = List.of("Invoice #", "Patient", "Issue Date", "Total", "Outstanding", "Status");
                @SuppressWarnings("unchecked")
                var data = (List<Map<String, Object>>) report.get("pendingInvoices");
                for (var r : data) {
                    rows.add(List.of(String.valueOf(r.get("invoiceNumber")), String.valueOf(r.get("patientName")),
                            String.valueOf(r.get("issueDate")), String.valueOf(r.get("totalAmount")),
                            String.valueOf(r.get("outstandingBalance")), String.valueOf(r.get("status"))));
                }
            }
            default -> {
                title = "Department Performance Report (" + report.get("startDate") + " to " + report.get("endDate") + ")";
                headers = List.of("Department", "Appointments", "Consultation Revenue");
                @SuppressWarnings("unchecked")
                var data = (List<Map<String, Object>>) report.get("departmentPerformance");
                for (var r : data) {
                    rows.add(List.of(String.valueOf(r.get("department")), String.valueOf(r.get("appointments")),
                            settings.getCurrencySymbol() + " " + r.get("consultationRevenue")));
                }
            }
        }
        return pdfService.generateAnalyticsReportPdf(title, headers, rows, settings, summaryMetrics);
    }

    String csv(Object val) {
        String s = val == null ? "" : String.valueOf(val);
        if (!s.isEmpty()) {
            char first = s.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                s = "'" + s;
            }
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
