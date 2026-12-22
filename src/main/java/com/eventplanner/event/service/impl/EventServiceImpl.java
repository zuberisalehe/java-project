package com.eventplanner.event.service.impl;

import com.eventplanner.auth.entity.User;
import com.eventplanner.auth.repository.UserRepository;
import com.eventplanner.budget.dto.CategoryBreakdownResponse;
import com.eventplanner.budget.entity.ExpenseCategory;
import com.eventplanner.event.dto.DashboardAnalyticsResponse;
import com.eventplanner.event.dto.DashboardStatsResponse;
import com.eventplanner.event.dto.EventRequest;
import com.eventplanner.event.dto.EventResponse;
import com.eventplanner.event.dto.EventSummaryResponse;
import com.eventplanner.event.entity.Event;
import com.eventplanner.event.entity.EventStatus;
import com.eventplanner.event.entity.EventType;
import com.eventplanner.event.mapper.EventMapper;
import com.eventplanner.event.repository.EventRepository;
import com.eventplanner.event.service.EventMetricsProvider;
import com.eventplanner.event.service.EventService;
import com.eventplanner.guest.entity.RsvpStatus;
import com.eventplanner.guest.repository.GuestRepository;
import com.eventplanner.shared.dto.PageResponse;
import com.eventplanner.shared.entity.BaseEntity;
import com.eventplanner.shared.exception.BusinessValidationException;
import com.eventplanner.shared.exception.ResourceNotFoundException;
import com.eventplanner.shared.util.MoneyUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Service implementation managing event lifecycle, ownership isolation, date validation,
 * search/filtering, and dashboard metrics.
 */
@Service
@Transactional
public class EventServiceImpl implements EventService {

    private static final Logger log = LoggerFactory.getLogger(EventServiceImpl.class);

    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final GuestRepository guestRepository;
    private final EventMetricsProvider metricsProvider;
    private final EventMapper eventMapper;

    public EventServiceImpl(
            EventRepository eventRepository,
            UserRepository userRepository,
            GuestRepository guestRepository,
            EventMetricsProvider metricsProvider,
            EventMapper eventMapper) {
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.guestRepository = guestRepository;
        this.metricsProvider = metricsProvider;
        this.eventMapper = eventMapper;
    }

    @Override
    public EventResponse createEvent(Long userId, EventRequest request) {
        LocalDate today = LocalDate.now(BaseEntity.BUSINESS_ZONE);
        validateNotPastDate(request.eventDate(), today);
        validateNonNegativeBudget(request.totalBudget());

        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Event event = eventMapper.toEntity(request, owner);
        Event saved = eventRepository.save(event);
        log.info("Event created: id={} ownerId={}", saved.getId(), userId);
        return eventMapper.toResponse(saved);
    }

    @Override
    public EventResponse updateEvent(Long eventId, Long userId, EventRequest request) {
        Event event = eventRepository.findByIdAndOwnerId(eventId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));

        LocalDate today = LocalDate.now(BaseEntity.BUSINESS_ZONE);
        // EVT-02: reject past date on update only if the event date is actually changed
        if (!request.eventDate().equals(event.getEventDate())) {
            validateNotPastDate(request.eventDate(), today);
        }
        validateNonNegativeBudget(request.totalBudget());

        eventMapper.updateEntity(event, request);
        Event saved = eventRepository.save(event);
        log.info("Event updated: id={} ownerId={}", saved.getId(), userId);
        return eventMapper.toResponse(saved);
    }

    @Override
    public void deleteEvent(Long eventId, Long userId) {
        Event event = eventRepository.findByIdAndOwnerId(eventId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        eventRepository.delete(event);
        log.info("Event deleted: id={} ownerId={}", eventId, userId);
    }

    @Override
    @Transactional(readOnly = true)
    public EventSummaryResponse getEvent(Long eventId, Long userId) {
        Event event = eventRepository.findByIdAndOwnerId(eventId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        return toSummary(event);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EventSummaryResponse> searchEvents(
            Long userId,
            String keyword,
            EventType type,
            EventStatus status,
            LocalDate from,
            LocalDate to,
            Pageable pageable) {

        String cleanKeyword = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        String statusName = status != null ? status.name() : null;
        LocalDate today = LocalDate.now(BaseEntity.BUSINESS_ZONE);

        Page<EventSummaryResponse> page = eventRepository
                .searchOwnerEvents(userId, cleanKeyword, type, statusName, from, to, today, pageable)
                .map(this::toSummary);

        return PageResponse.from(page);
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardStatsResponse getDashboardStats(Long userId) {
        LocalDate today = LocalDate.now(BaseEntity.BUSINESS_ZONE);
        long totalEvents = eventRepository.countByOwnerId(userId);
        long upcomingEvents = eventRepository.countByOwnerIdAndEventDateGreaterThanEqual(userId, today);
        long pendingGuests = guestRepository.countByEventOwnerIdAndStatus(userId, RsvpStatus.PENDING);

        Event nextEvent = eventRepository
                .findFirstByOwnerIdAndEventDateGreaterThanEqualOrderByEventDateAsc(userId, today)
                .orElse(null);

        Long nextId = nextEvent != null ? nextEvent.getId() : null;
        String nextTitle = nextEvent != null ? nextEvent.getTitle() : null;
        Long nextDays = nextEvent != null ? ChronoUnit.DAYS.between(today, nextEvent.getEventDate()) : null;

        return new DashboardStatsResponse(
                totalEvents,
                upcomingEvents,
                pendingGuests,
                nextId,
                nextTitle,
                nextDays
        );
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardAnalyticsResponse getDashboardAnalytics(Long userId) {
        LocalDate today = LocalDate.now(BaseEntity.BUSINESS_ZONE);
        List<EventSummaryResponse> allEvents = eventRepository
                .searchOwnerEvents(userId, null, null, null, null, null, today, PageRequest.of(0, 100))
                .map(this::toSummary)
                .getContent();

        BigDecimal totalBudget = BigDecimal.ZERO.setScale(MoneyUtil.SCALE, MoneyUtil.ROUNDING);
        BigDecimal totalSpent = BigDecimal.ZERO.setScale(MoneyUtil.SCALE, MoneyUtil.ROUNDING);
        Map<ExpenseCategory, BigDecimal> categoryTotals = new EnumMap<>(ExpenseCategory.class);
        Set<LocalDate> eventDates = new HashSet<>();

        List<String> trendLabels = new ArrayList<>();
        List<BigDecimal> trendSpent = new ArrayList<>();
        List<BigDecimal> trendBudget = new ArrayList<>();

        long invited = 0L;
        long attending = 0L;
        long maybe = 0L;
        long pending = 0L;
        long declined = 0L;
        long totalTasks = 0L;
        long completedTasks = 0L;

        for (EventSummaryResponse ev : allEvents) {
            totalBudget = totalBudget.add(ev.budget().totalBudget());
            totalSpent = totalSpent.add(ev.budget().totalSpent());
            eventDates.add(ev.eventDate());

            if (trendLabels.size() < 8) {
                trendLabels.add(shortenTitle(ev.title()));
                trendSpent.add(ev.budget().totalSpent());
                trendBudget.add(ev.budget().totalBudget());
            }

            for (CategoryBreakdownResponse cat : ev.budget().byCategory()) {
                categoryTotals.merge(cat.category(), cat.total(), BigDecimal::add);
            }

            invited += ev.guests().invited();
            attending += ev.guests().attending();
            maybe += ev.guests().maybe();
            pending += ev.guests().pending();
            declined += ev.guests().declined();

            totalTasks += ev.tasks().total();
            completedTasks += ev.tasks().completed();
        }

        final BigDecimal finalTotalSpent = totalSpent;
        List<DashboardAnalyticsResponse.CategoryShareItem> topCategories = categoryTotals.entrySet().stream()
                .sorted(Map.Entry.<ExpenseCategory, BigDecimal>comparingByValue(Comparator.reverseOrder()))
                .map(entry -> new DashboardAnalyticsResponse.CategoryShareItem(
                        entry.getKey(),
                        MoneyUtil.normalize(entry.getValue()),
                        MoneyUtil.categoryPercent(entry.getValue(), finalTotalSpent)
                ))
                .toList();

        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<DashboardAnalyticsResponse.CalendarDayItem> calendarDays = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            LocalDate day = weekStart.plusDays(i);
            calendarDays.add(new DashboardAnalyticsResponse.CalendarDayItem(
                    day,
                    day.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                    day.getDayOfMonth(),
                    day.equals(today),
                    eventDates.contains(day)
            ));
        }

        String monthLabel = today.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH));
        return new DashboardAnalyticsResponse(
                totalBudget,
                totalSpent,
                formatCompactTzs(totalSpent),
                monthLabel,
                calendarDays,
                trendLabels,
                trendSpent,
                trendBudget,
                topCategories,
                invited,
                toWholePercent(attending, invited),
                toWholePercent(maybe, invited),
                toWholePercent(pending, invited),
                toWholePercent(declined, invited),
                toWholePercent(completedTasks, totalTasks)
        );
    }

    private int toWholePercent(long part, long total) {
        if (total <= 0) {
            return 0;
        }
        return BigDecimal.valueOf(part)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 0, RoundingMode.HALF_UP)
                .intValue();
    }

    private String shortenTitle(String title) {
        if (title == null) {
            return "";
        }
        return title.length() > 16 ? title.substring(0, 14) + ".." : title;
    }

    private String formatCompactTzs(BigDecimal amount) {
        BigDecimal normalized = MoneyUtil.normalize(amount);
        BigDecimal million = new BigDecimal("1000000");
        BigDecimal thousand = new BigDecimal("1000");
        if (normalized.compareTo(million) >= 0) {
            return normalized.divide(million, 1, RoundingMode.HALF_UP) + "M";
        }
        if (normalized.compareTo(thousand) >= 0) {
            return normalized.divide(thousand, 1, RoundingMode.HALF_UP) + "K";
        }
        return normalized.setScale(0, RoundingMode.HALF_UP).toPlainString();
    }

    private EventSummaryResponse toSummary(Event event) {
        return eventMapper.toSummaryResponse(
                event,
                metricsProvider.getBudgetSummary(event.getId(), event.getTotalBudget(), event.getCurrency()),
                metricsProvider.getGuestStats(event.getId()),
                metricsProvider.getTaskProgress(event.getId())
        );
    }

    private void validateNotPastDate(LocalDate eventDate, LocalDate today) {
        if (eventDate.isBefore(today)) {
            throw new BusinessValidationException("eventDate", "Date cannot be in the past");
        }
    }

    private void validateNonNegativeBudget(BigDecimal totalBudget) {
        if (totalBudget != null && totalBudget.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException("totalBudget", "Budget cannot be negative");
        }
    }
}
