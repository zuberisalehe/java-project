package com.eventplanner.report.service;

import com.eventplanner.budget.dto.BudgetItemResponse;
import com.eventplanner.budget.dto.BudgetSummaryResponse;
import com.eventplanner.budget.service.BudgetService;
import com.eventplanner.event.entity.Event;
import com.eventplanner.event.repository.EventRepository;
import com.eventplanner.guest.entity.Guest;
import com.eventplanner.guest.entity.RsvpStatus;
import com.eventplanner.guest.repository.GuestRepository;
import com.eventplanner.shared.exception.BusinessValidationException;
import com.eventplanner.shared.exception.ResourceNotFoundException;
import com.eventplanner.shared.entity.BaseEntity;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class EventReportService {

    private final EventRepository eventRepository;
    private final GuestRepository guestRepository;
    private final BudgetService budgetService;

    public EventReportService(
            EventRepository eventRepository,
            GuestRepository guestRepository,
            BudgetService budgetService) {
        this.eventRepository = eventRepository;
        this.guestRepository = guestRepository;
        this.budgetService = budgetService;
    }

    public byte[] budgetPdf(Long eventId, Long userId) {
        Event event = requireOwnedEvent(eventId, userId);
        BudgetSummaryResponse summary = budgetService.getSummary(eventId, userId);
        List<BudgetItemResponse> items = budgetService.listExpenses(eventId, userId);

        return createPdf(document -> {
            addTitle(document, "Budget report — " + event.getTitle());
            document.add(new Paragraph("Event date: " + event.getEventDate()));
            document.add(new Paragraph("Generated: " + LocalDate.now(BaseEntity.BUSINESS_ZONE)));
            document.add(new Paragraph(" "));

            PdfPTable summaryTable = table("Total budget", "Total spent", "Remaining", "Used");
            summaryTable.addCell(money(summary.currency(), summary.totalBudget()));
            summaryTable.addCell(money(summary.currency(), summary.totalSpent()));
            summaryTable.addCell(money(summary.currency(), summary.remaining()));
            summaryTable.addCell(summary.percentUsed() + "%");
            document.add(summaryTable);
            document.add(new Paragraph(" "));

            PdfPTable expenseTable = table("Item", "Category", "Cost", "Notes");
            for (BudgetItemResponse item : items) {
                expenseTable.addCell(item.itemName());
                expenseTable.addCell(item.category().name());
                expenseTable.addCell(money(summary.currency(), item.cost()));
                expenseTable.addCell(item.notes() == null ? "" : item.notes());
            }
            document.add(expenseTable);
            document.add(new Paragraph(" "));
            PdfPTable categoryTable = table("Category", "Spent", "Share");
            summary.byCategory().forEach(category -> {
                categoryTable.addCell(category.category().name());
                categoryTable.addCell(money(summary.currency(), category.total()));
                categoryTable.addCell(category.percent() + "%");
            });
            document.add(categoryTable);
        });
    }

    public byte[] guestPdf(Long eventId, Long userId, RsvpStatus status) {
        Event event = requireOwnedEvent(eventId, userId);
        List<Guest> guests = guestRepository.findForExport(eventId, status);
        return createPdf(document -> {
            addTitle(document, "Guest list — " + event.getTitle());
            document.add(new Paragraph("Event date: " + event.getEventDate()));
            document.add(new Paragraph("Generated: " + LocalDate.now(BaseEntity.BUSINESS_ZONE)));
            document.add(new Paragraph(" "));

            PdfPTable guestTable = table("Name", "Phone", "Email", "Status", "Party size");
            for (Guest guest : guests) {
                guestTable.addCell(guest.getFullName());
                guestTable.addCell(guest.getPhone() == null ? "" : guest.getPhone());
                guestTable.addCell(guest.getEmail() == null ? "" : guest.getEmail());
                guestTable.addCell(guest.getStatus().name());
                guestTable.addCell(Integer.toString(guest.getPartySize()));
            }
            document.add(guestTable);
        });
    }

    public byte[] guestExcel(Long eventId, Long userId, RsvpStatus status) {
        Event event = requireOwnedEvent(eventId, userId);
        List<Guest> guests = guestRepository.findForExport(eventId, status);
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Guests");
            Row title = sheet.createRow(0);
            title.createCell(0).setCellValue("Guest list — " + event.getTitle());
            Row header = sheet.createRow(2);
            String[] columns = {"Name", "Phone", "Email", "Status", "Party size"};
            for (int i = 0; i < columns.length; i++) {
                header.createCell(i).setCellValue(columns[i]);
            }
            int rowNumber = 3;
            for (Guest guest : guests) {
                Row row = sheet.createRow(rowNumber++);
                row.createCell(0).setCellValue(guest.getFullName());
                row.createCell(1).setCellValue(guest.getPhone() == null ? "" : guest.getPhone());
                row.createCell(2).setCellValue(guest.getEmail() == null ? "" : guest.getEmail());
                row.createCell(3).setCellValue(guest.getStatus().name());
                row.createCell(4).setCellValue(guest.getPartySize());
            }
            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Could not generate guest Excel export", ex);
        }
    }

    public byte[] guestExport(Long eventId, Long userId, String format, RsvpStatus status) {
        if ("pdf".equalsIgnoreCase(format)) {
            return guestPdf(eventId, userId, status);
        }
        if ("xlsx".equalsIgnoreCase(format)) {
            return guestExcel(eventId, userId, status);
        }
        throw new BusinessValidationException("format", "Export format must be pdf or xlsx");
    }

    private Event requireOwnedEvent(Long eventId, Long userId) {
        return eventRepository.findByIdAndOwnerId(eventId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
    }

    private byte[] createPdf(PdfContent content) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfWriter.getInstance(document, output);
            document.open();
            content.write(document);
            document.close();
            return output.toByteArray();
        } catch (DocumentException | IOException ex) {
            throw new IllegalStateException("Could not generate PDF report", ex);
        }
    }

    private void addTitle(Document document, String title) throws DocumentException {
        Font font = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
        Paragraph heading = new Paragraph(title, font);
        heading.setAlignment(Element.ALIGN_CENTER);
        document.add(heading);
        document.add(new Paragraph(" "));
    }

    private PdfPTable table(String... headers) {
        PdfPTable table = new PdfPTable(headers.length);
        table.setWidthPercentage(100);
        for (String header : headers) {
            Font font = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
            table.addCell(new Phrase(header, font));
        }
        return table;
    }

    private String money(String currency, java.math.BigDecimal amount) {
        return currency + " " + amount.toPlainString();
    }

    @FunctionalInterface
    private interface PdfContent {
        void write(Document document) throws DocumentException;
    }
}
