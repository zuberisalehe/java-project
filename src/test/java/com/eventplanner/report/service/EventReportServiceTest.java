package com.eventplanner.report.service;

import com.eventplanner.budget.dto.BudgetSummaryResponse;
import com.eventplanner.budget.service.BudgetService;
import com.eventplanner.event.entity.Event;
import com.eventplanner.event.repository.EventRepository;
import com.eventplanner.guest.entity.Guest;
import com.eventplanner.guest.entity.RsvpStatus;
import com.eventplanner.guest.repository.GuestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventReportServiceTest {

    @Mock
    private EventRepository eventRepository;
    @Mock
    private GuestRepository guestRepository;
    @Mock
    private BudgetService budgetService;

    private EventReportService reportService;
    private Event event;

    @BeforeEach
    void setUp() {
        reportService = new EventReportService(eventRepository, guestRepository, budgetService);
        event = new Event();
        event.setId(7L);
        event.setTitle("Neema's wedding");
        event.setEventDate(LocalDate.of(2027, 6, 12));
        when(eventRepository.findByIdAndOwnerId(7L, 3L)).thenReturn(Optional.of(event));
    }

    @Test
    void guestPdfIsGeneratedAndStatusFilterIsApplied() {
        Guest guest = guest("Asha Mushi", RsvpStatus.ATTENDING);
        when(guestRepository.findForExport(7L, RsvpStatus.ATTENDING)).thenReturn(List.of(guest));

        byte[] report = reportService.guestPdf(7L, 3L, RsvpStatus.ATTENDING);

        assertTrue(new String(report, 0, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF"));
        verify(guestRepository).findForExport(7L, RsvpStatus.ATTENDING);
    }

    @Test
    void guestExcelIsGeneratedWithGuests() {
        when(guestRepository.findForExport(7L, null))
                .thenReturn(List.of(guest("Asha Mushi", RsvpStatus.PENDING)));

        byte[] report = reportService.guestExcel(7L, 3L, null);

        assertTrue(report.length > 4);
        assertTrue(report[0] == 'P' && report[1] == 'K');
    }

    @Test
    void budgetPdfIsGeneratedForOwnedEvent() {
        when(budgetService.getSummary(7L, 3L)).thenReturn(new BudgetSummaryResponse(
                7L, "TZS", new BigDecimal("1000.00"), new BigDecimal("250.00"),
                new BigDecimal("750.00"), new BigDecimal("25.00"), false, List.of()));
        when(budgetService.listExpenses(7L, 3L)).thenReturn(List.of());

        byte[] report = reportService.budgetPdf(7L, 3L);

        assertTrue(new String(report, 0, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF"));
    }

    private Guest guest(String name, RsvpStatus status) {
        Guest guest = new Guest();
        guest.setFullName(name);
        guest.setStatus(status);
        guest.setPartySize(2);
        return guest;
    }
}
