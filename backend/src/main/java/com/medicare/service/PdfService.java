package com.medicare.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.medicare.entity.*;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class PdfService {
    private static final Color DARK_GREEN = new Color(6, 95, 70);
    private static final Color SOFT_GREEN = new Color(236, 253, 245);
    private static final Color BORDER_GREY = new Color(226, 232, 240);
    private static final Color TEXT_DARK = new Color(15, 23, 42);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);

    private static final Font HEADER_FONT = new Font(Font.HELVETICA, 18, Font.BOLD, Color.WHITE);
    private static final Font SUBHEADER_FONT = new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(209, 250, 229));
    private static final Font TITLE_FONT = new Font(Font.HELVETICA, 13, Font.BOLD, DARK_GREEN);
    private static final Font BOLD_FONT = new Font(Font.HELVETICA, 10, Font.BOLD, TEXT_DARK);
    private static final Font BODY_FONT = new Font(Font.HELVETICA, 10, Font.NORMAL, TEXT_DARK);
    private static final Font MUTED_FONT = new Font(Font.HELVETICA, 9, Font.NORMAL, TEXT_MUTED);
    private static final Font TH_FONT = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);

    public byte[] generatePrescriptionPdf(Prescription rx, HospitalSettings settings) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter.getInstance(doc, out);
        doc.open();

        addHospitalBanner(doc, settings, "MEDICAL PRESCRIPTION", rx.getPrescriptionCode());

        PdfPTable info = new PdfPTable(2);
        info.setWidthPercentage(100);
        info.setSpacingBefore(12);
        info.setSpacingAfter(12);
        addInfoCell(info, "Patient Details",
                rx.getPatient().getFullName() + " (" + rx.getPatient().getPatientCode() + ")\n"
                        + "Gender: " + rx.getPatient().getGender() + " | Phone: " + rx.getPatient().getPhone() + "\n"
                        + "Blood Group: " + safe(rx.getPatient().getBloodGroup()));
        addInfoCell(info, "Prescribing Physician",
                "Dr. " + rx.getDoctor().getFullName() + " (" + rx.getDoctor().getDoctorCode() + ")\n"
                        + rx.getDoctor().getSpecialization() + " | " + rx.getDoctor().getDepartment().getName() + "\n"
                        + "Date: " + rx.getPrescriptionDate());
        doc.add(info);

        Paragraph rxHeading = new Paragraph("Rx — Prescribed Medications", TITLE_FONT);
        rxHeading.setSpacingAfter(8);
        doc.add(rxHeading);

        PdfPTable table = new PdfPTable(new float[]{3.2f, 1.5f, 1.8f, 1.4f, 1f, 2.5f});
        table.setWidthPercentage(100);
        addTableHeader(table, "Medicine", "Dosage", "Frequency", "Duration", "Qty", "Instructions");
        for (PrescriptionItem item : rx.getItems()) {
            addTableCell(table, item.getMedicineName());
            addTableCell(table, item.getDosage());
            addTableCell(table, item.getFrequency());
            addTableCell(table, item.getDuration());
            addTableCell(table, String.valueOf(item.getQuantity()));
            addTableCell(table, safe(item.getInstructions()));
        }
        doc.add(table);

        if (rx.getNotes() != null && !rx.getNotes().isBlank()) {
            Paragraph notes = new Paragraph("\nClinical Notes: " + rx.getNotes(), BODY_FONT);
            notes.setSpacingBefore(10);
            doc.add(notes);
        }

        addFooter(doc, settings, "Authorized Digital Prescription");
        doc.close();
        return out.toByteArray();
    }

    public byte[] generateInvoicePdf(Invoice inv, HospitalSettings settings) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter.getInstance(doc, out);
        doc.open();

        addHospitalBanner(doc, settings, "TAX INVOICE & BILLING STATEMENT", inv.getInvoiceNumber());

        PdfPTable info = new PdfPTable(2);
        info.setWidthPercentage(100);
        info.setSpacingBefore(12);
        info.setSpacingAfter(12);
        addInfoCell(info, "Billed To",
                inv.getPatient().getFullName() + " (" + inv.getPatient().getPatientCode() + ")\n"
                        + "Phone: " + inv.getPatient().getPhone() + "\n"
                        + safe(inv.getPatient().getAddress()));
        addInfoCell(info, "Invoice Details",
                "Issue Date: " + inv.getIssueDate() + "\n"
                        + "Due Date: " + (inv.getDueDate() != null ? inv.getDueDate() : "-") + "\n"
                        + "Status: " + inv.getStatus().name().replace('_', ' '));
        doc.add(info);

        PdfPTable table = new PdfPTable(new float[]{1.8f, 4.2f, 1f, 1.5f, 1.5f});
        table.setWidthPercentage(100);
        addTableHeader(table, "Category", "Description", "Qty", "Unit Price", "Total");
        String currency = settings.getCurrencySymbol();
        for (InvoiceItem item : inv.getItems()) {
            addTableCell(table, item.getItemType());
            addTableCell(table, item.getDescription());
            addTableCell(table, String.valueOf(item.getQuantity()));
            addTableCell(table, currency + " " + formatMoney(item.getUnitPrice()));
            addTableCell(table, currency + " " + formatMoney(item.getLineTotal()));
        }
        doc.add(table);

        PdfPTable summary = new PdfPTable(2);
        summary.setWidthPercentage(45);
        summary.setHorizontalAlignment(Element.ALIGN_RIGHT);
        summary.setSpacingBefore(12);
        addSummaryRow(summary, "Subtotal", currency + " " + formatMoney(inv.getSubtotal()), false);
        addSummaryRow(summary, "Discount", "- " + currency + " " + formatMoney(inv.getDiscountAmount()), false);
        addSummaryRow(summary, "Tax (" + inv.getTaxRate() + "%)", currency + " " + formatMoney(inv.getTaxAmount()), false);
        addSummaryRow(summary, "Total Amount", currency + " " + formatMoney(inv.getTotalAmount()), true);
        addSummaryRow(summary, "Amount Paid", currency + " " + formatMoney(inv.getPaidAmount()), false);
        addSummaryRow(summary, "Outstanding Balance", currency + " " + formatMoney(inv.getOutstandingBalance()), true);
        doc.add(summary);

        if (inv.getNotes() != null && !inv.getNotes().isBlank()) {
            doc.add(new Paragraph("\nNotes: " + inv.getNotes(), MUTED_FONT));
        }
        addFooter(doc, settings, "Thank you for choosing " + settings.getHospitalName());
        doc.close();
        return out.toByteArray();
    }

    public byte[] generateLabReportPdf(LabTest lt, HospitalSettings settings) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter.getInstance(doc, out);
        doc.open();

        addHospitalBanner(doc, settings, "LABORATORY DIAGNOSTIC REPORT", lt.getRequestCode());

        PdfPTable info = new PdfPTable(2);
        info.setWidthPercentage(100);
        info.setSpacingBefore(12);
        info.setSpacingAfter(12);
        addInfoCell(info, "Patient Details",
                lt.getPatient().getFullName() + " (" + lt.getPatient().getPatientCode() + ")\n"
                        + "Gender: " + lt.getPatient().getGender() + " | DOB: " + lt.getPatient().getDateOfBirth() + "\n"
                        + "Phone: " + lt.getPatient().getPhone());
        addInfoCell(info, "Test Information",
                "Test: " + lt.getTestName() + " (" + lt.getCategory() + ")\n"
                        + "Ordered By: " + (lt.getDoctor() != null ? "Dr. " + lt.getDoctor().getFullName() : "Walk-in / Self") + "\n"
                        + "Sample ID: " + safe(lt.getSampleId()) + " | Status: " + lt.getStatus().name());
        doc.add(info);

        LabResult res = lt.getLabResult();
        PdfPTable table = new PdfPTable(new float[]{2.5f, 2f, 2f, 1.2f, 1.8f});
        table.setWidthPercentage(100);
        addTableHeader(table, "Parameter", "Observed Value", "Reference Range", "Unit", "Interpretation");
        if (res != null) {
            addTableCell(table, lt.getTestName());
            addTableCell(table, res.getResultValue());
            addTableCell(table, safe(res.getReferenceRange()));
            addTableCell(table, safe(res.getUnit()));
            addTableCell(table, safe(res.getInterpretation()));
        } else {
            addTableCell(table, lt.getTestName());
            addTableCell(table, "Pending");
            addTableCell(table, "-");
            addTableCell(table, "-");
            addTableCell(table, "-");
        }
        doc.add(table);

        if (res != null && res.getRemarks() != null && !res.getRemarks().isBlank()) {
            Paragraph remarks = new Paragraph("\nPathologist / Technician Remarks: " + res.getRemarks(), BODY_FONT);
            remarks.setSpacingBefore(10);
            doc.add(remarks);
        }
        if (res != null) {
            String completedStr = res.getCompletedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            doc.add(new Paragraph("\nVerified By: "
                    + (res.getEnteredBy() != null ? res.getEnteredBy().getFullName() : "Laboratory Team")
                    + " | Completed At: " + completedStr, MUTED_FONT));
        }

        addFooter(doc, settings, "Confidential Diagnostic Report");
        doc.close();
        return out.toByteArray();
    }

    public byte[] generateAnalyticsReportPdf(String title, List<String> headers, List<List<String>> rows, HospitalSettings settings, Map<String, String> summaryMetrics) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4.rotate(), 32, 32, 32, 32);
        PdfWriter.getInstance(doc, out);
        doc.open();

        addHospitalBanner(doc, settings, title.toUpperCase(), "Analytics Export");

        if (summaryMetrics != null && !summaryMetrics.isEmpty()) {
            Paragraph sp = new Paragraph("Key Metrics Summary", TITLE_FONT);
            sp.setSpacingBefore(10);
            sp.setSpacingAfter(6);
            doc.add(sp);
            PdfPTable mTable = new PdfPTable(Math.min(4, summaryMetrics.size()));
            mTable.setWidthPercentage(100);
            for (Map.Entry<String, String> e : summaryMetrics.entrySet()) {
                addInfoCell(mTable, e.getKey(), e.getValue());
            }
            doc.add(mTable);
        }

        if (headers != null && !headers.isEmpty()) {
            PdfPTable table = new PdfPTable(headers.size());
            table.setWidthPercentage(100);
            table.setSpacingBefore(14);
            addTableHeader(table, headers.toArray(new String[0]));
            for (List<String> row : rows) {
                for (String cell : row) {
                    addTableCell(table, safe(cell));
                }
            }
            doc.add(table);
        }

        addFooter(doc, settings, "Generated by MediCare Analytics Engine");
        doc.close();
        return out.toByteArray();
    }

    private void addHospitalBanner(Document doc, HospitalSettings settings, String docTitle, String code) {
        PdfPTable banner = new PdfPTable(2);
        banner.setWidthPercentage(100);
        banner.setWidths(new float[]{3f, 1.5f});

        PdfPCell left = new PdfPCell();
        left.setBackgroundColor(DARK_GREEN);
        left.setBorder(Rectangle.NO_BORDER);
        left.setPadding(14);
        left.addElement(new Paragraph(settings.getHospitalName(), HEADER_FONT));
        left.addElement(new Paragraph(safe(settings.getAddress()) + " | " + safe(settings.getPhone()), SUBHEADER_FONT));
        banner.addCell(left);

        PdfPCell right = new PdfPCell();
        right.setBackgroundColor(DARK_GREEN);
        right.setBorder(Rectangle.NO_BORDER);
        right.setPadding(14);
        right.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph dt = new Paragraph(docTitle, new Font(Font.HELVETICA, 10, Font.BOLD, Color.WHITE));
        dt.setAlignment(Element.ALIGN_RIGHT);
        Paragraph cd = new Paragraph(code, new Font(Font.HELVETICA, 12, Font.BOLD, new Color(167, 243, 208)));
        cd.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(dt);
        right.addElement(cd);
        banner.addCell(right);

        doc.add(banner);
    }

    private void addInfoCell(PdfPTable table, String heading, String content) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(SOFT_GREEN);
        cell.setBorderColor(BORDER_GREY);
        cell.setPadding(10);
        cell.addElement(new Paragraph(heading, TITLE_FONT));
        cell.addElement(new Paragraph(content, BODY_FONT));
        table.addCell(cell);
    }

    private void addTableHeader(PdfPTable table, String... titles) {
        for (String t : titles) {
            PdfPCell cell = new PdfPCell(new Phrase(t, TH_FONT));
            cell.setBackgroundColor(DARK_GREEN);
            cell.setBorderColor(DARK_GREEN);
            cell.setPadding(8);
            table.addCell(cell);
        }
    }

    private void addTableCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "-", BODY_FONT));
        cell.setBorderColor(BORDER_GREY);
        cell.setPadding(7);
        table.addCell(cell);
    }

    private void addSummaryRow(PdfPTable table, String label, String value, boolean highlight) {
        PdfPCell l = new PdfPCell(new Phrase(label, highlight ? BOLD_FONT : BODY_FONT));
        l.setBorderColor(BORDER_GREY);
        l.setBackgroundColor(highlight ? SOFT_GREEN : Color.WHITE);
        l.setPadding(6);
        PdfPCell v = new PdfPCell(new Phrase(value, highlight ? BOLD_FONT : BODY_FONT));
        v.setBorderColor(BORDER_GREY);
        v.setBackgroundColor(highlight ? SOFT_GREEN : Color.WHITE);
        v.setHorizontalAlignment(Element.ALIGN_RIGHT);
        v.setPadding(6);
        table.addCell(l);
        table.addCell(v);
    }

    private void addFooter(Document doc, HospitalSettings settings, String note) {
        Paragraph footer = new Paragraph(
                "\n" + note + " | Reg: " + safe(settings.getRegistrationNumber()) + " | GST: " + safe(settings.getGstNumber()),
                MUTED_FONT);
        footer.setSpacingBefore(18);
        footer.setAlignment(Element.ALIGN_CENTER);
        doc.add(footer);
    }

    private String formatMoney(BigDecimal val) {
        return val == null ? "0.00" : String.format("%.2f", val);
    }

    private String safe(String val) {
        return val == null || val.isBlank() ? "-" : val;
    }
}
