package com.denmentor.service;

import com.denmentor.entity.Invoice;
import com.denmentor.entity.Organization;
import com.denmentor.entity.Prescription;
import com.denmentor.entity.PrescriptionItem;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
public class PdfGenerationService {

    private static final Color BRAND_TEAL = new Color(13, 148, 136);
    private static final Color SLATE_DARK = new Color(15, 23, 42);
    private static final Color SLATE_MUTED = new Color(100, 116, 139);
    private static final Color LIGHT_BG = new Color(241, 245, 249);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy")
            .withZone(ZoneId.of("Asia/Kolkata"));
    private static final DateTimeFormatter LOCAL_DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    public byte[] generatePrescriptionPdf(Prescription rx, Organization org) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font clinicFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, BRAND_TEAL);
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, SLATE_DARK);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, SLATE_MUTED);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, SLATE_DARK);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, SLATE_DARK);

            doc.add(new Paragraph(org.getName(), clinicFont));
            doc.add(new Paragraph(rx.getBranch().getName() + " • " + rx.getBranch().getAddress(), labelFont));
            doc.add(new Paragraph("Phone: " + rx.getBranch().getPhone() +
                    (rx.getBranch().getEmail() != null ? " | Email: " + rx.getBranch().getEmail() : ""), labelFont));
            doc.add(new Paragraph(" "));

            doc.add(new Paragraph("PRESCRIPTION #" + rx.getPrescriptionNumber(), titleFont));
            doc.add(new Paragraph("Date: " + LOCAL_DATE_FMT.format(rx.getPrescriptionDate()), bodyFont));
            doc.add(new Paragraph(" "));

            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setSpacingAfter(14);

            PdfPCell patCell = new PdfPCell();
            patCell.setBorderColor(LIGHT_BG);
            patCell.setPadding(8);
            patCell.addElement(new Phrase("PATIENT DETAILS\n", labelFont));
            patCell.addElement(new Phrase(rx.getPatient().getFullName() + " (" + rx.getPatient().getPatientCode() + ")\n", boldFont));
            patCell.addElement(new Phrase("Phone: " + rx.getPatient().getPhone() +
                    (rx.getPatient().getAge() != null ? " | Age: " + rx.getPatient().getAge() : ""), bodyFont));
            meta.addCell(patCell);

            PdfPCell docCell = new PdfPCell();
            docCell.setBorderColor(LIGHT_BG);
            docCell.setPadding(8);
            docCell.addElement(new Phrase("PRESCRIBING DOCTOR\n", labelFont));
            docCell.addElement(new Phrase("Dr. " + rx.getDoctorUser().getFullName() + "\n", boldFont));
            if (rx.getDoctorUser().getRegistrationNumber() != null) {
                docCell.addElement(new Phrase("Reg No: " + rx.getDoctorUser().getRegistrationNumber(), bodyFont));
            }
            meta.addCell(docCell);
            doc.add(meta);

            if (rx.getDiagnosis() != null && !rx.getDiagnosis().isBlank()) {
                doc.add(new Paragraph("Diagnosis: " + rx.getDiagnosis(), boldFont));
                doc.add(new Paragraph(" "));
            }

            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{2.4f, 1.2f, 1.3f, 1.1f, 2.0f});
            addHeaderCell(table, "Medicine", boldFont);
            addHeaderCell(table, "Dosage", boldFont);
            addHeaderCell(table, "Frequency", boldFont);
            addHeaderCell(table, "Duration", boldFont);
            addHeaderCell(table, "Instructions", boldFont);

            for (PrescriptionItem item : rx.getItems()) {
                table.addCell(new PdfPCell(new Phrase(item.getMedicineName(), boldFont)));
                table.addCell(new PdfPCell(new Phrase(item.getDosage(), bodyFont)));
                table.addCell(new PdfPCell(new Phrase(item.getFrequency(), bodyFont)));
                table.addCell(new PdfPCell(new Phrase(item.getDuration(), bodyFont)));
                table.addCell(new PdfPCell(new Phrase(item.getInstructions() == null ? "-" : item.getInstructions(), bodyFont)));
            }
            doc.add(table);

            if (rx.getAdditionalNotes() != null && !rx.getAdditionalNotes().isBlank()) {
                doc.add(new Paragraph(" "));
                doc.add(new Paragraph("Additional Notes: " + rx.getAdditionalNotes(), bodyFont));
            }

            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Generated digitally via Den Mentor Dental Practice Platform", labelFont));
            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate prescription PDF", ex);
        }
    }

    public byte[] generateInvoicePdf(Invoice invoice) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, BRAND_TEAL);
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, SLATE_DARK);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, SLATE_MUTED);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, SLATE_DARK);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, SLATE_DARK);

            Paragraph header = new Paragraph("DEN MENTOR", brandFont);
            doc.add(header);
            doc.add(new Paragraph("Dental Clinic Management SaaS Platform", labelFont));
            doc.add(new Paragraph(" "));

            Paragraph invTitle = new Paragraph("TAX INVOICE — " + invoice.getInvoiceNumber(), titleFont);
            doc.add(invTitle);
            doc.add(new Paragraph("Issued Date: " + DATE_FMT.format(invoice.getIssuedAt()), bodyFont));
            doc.add(new Paragraph(" "));

            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setSpacingAfter(16);

            PdfPCell billTo = new PdfPCell();
            billTo.setBorderColor(LIGHT_BG);
            billTo.setPadding(10);
            billTo.addElement(new Phrase("BILLED TO\n", labelFont));
            billTo.addElement(new Phrase(invoice.getBillingName() + "\n", boldFont));
            billTo.addElement(new Phrase(invoice.getBillingEmail() + "\n", bodyFont));
            if (invoice.getBillingAddress() != null) {
                billTo.addElement(new Phrase(invoice.getBillingAddress(), bodyFont));
            }
            meta.addCell(billTo);

            PdfPCell period = new PdfPCell();
            period.setBorderColor(LIGHT_BG);
            period.setPadding(10);
            period.addElement(new Phrase("SUBSCRIPTION PERIOD\n", labelFont));
            period.addElement(new Phrase(invoice.getPlanName() + " (" + invoice.getBillingCycle() + ")\n", boldFont));
            period.addElement(new Phrase("Start: " + DATE_FMT.format(invoice.getPeriodStart()) + "\n", bodyFont));
            period.addElement(new Phrase("End: " + DATE_FMT.format(invoice.getPeriodEnd()), bodyFont));
            meta.addCell(period);
            doc.add(meta);

            PdfPTable table = new PdfPTable(3);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{3.5f, 1.5f, 1.5f});

            addHeaderCell(table, "Description", boldFont);
            addHeaderCell(table, "Cycle", boldFont);
            addHeaderCell(table, "Amount (INR)", boldFont);

            table.addCell(new PdfPCell(new Phrase("Den Mentor " + invoice.getPlanName() + " Subscription", bodyFont)));
            table.addCell(new PdfPCell(new Phrase(invoice.getBillingCycle(), bodyFont)));
            PdfPCell amtCell = new PdfPCell(new Phrase("INR " + invoice.getSubtotalInr(), bodyFont));
            amtCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            table.addCell(amtCell);

            table.addCell(new PdfPCell(new Phrase("GST", bodyFont)));
            table.addCell(new PdfPCell(new Phrase("-", bodyFont)));
            PdfPCell taxCell = new PdfPCell(new Phrase("INR " + invoice.getTaxInr(), bodyFont));
            taxCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            table.addCell(taxCell);

            PdfPCell totalLabel = new PdfPCell(new Phrase("Total Paid", boldFont));
            totalLabel.setBackgroundColor(LIGHT_BG);
            table.addCell(totalLabel);
            PdfPCell empty = new PdfPCell(new Phrase("", boldFont));
            empty.setBackgroundColor(LIGHT_BG);
            table.addCell(empty);
            PdfPCell totalVal = new PdfPCell(new Phrase("INR " + invoice.getTotalInr(), boldFont));
            totalVal.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totalVal.setBackgroundColor(LIGHT_BG);
            table.addCell(totalVal);

            doc.add(table);
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Thank you for choosing Den Mentor for your dental practice.", labelFont));
            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate invoice PDF", ex);
        }
    }

    private void addHeaderCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(LIGHT_BG);
        cell.setPadding(8);
        table.addCell(cell);
    }
}
