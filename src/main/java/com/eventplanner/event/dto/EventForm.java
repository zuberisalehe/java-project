package com.eventplanner.event.dto;

import com.eventplanner.event.entity.EventType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Thymeleaf form-backing object for creating and editing events.
 */
public class EventForm {

    @NotBlank(message = "Title is required")
    @Size(max = 150, message = "Title must not exceed 150 characters")
    private String title;

    @NotNull(message = "Event type is required")
    private EventType type = EventType.WEDDING;

    @NotNull(message = "Event date is required")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate eventDate;

    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime eventTime;

    @Size(max = 255, message = "Location must not exceed 255 characters")
    private String location;

    @Size(max = 5000, message = "Description must not exceed 5000 characters")
    private String description;

    @DecimalMin(value = "0.00", message = "Budget cannot be negative")
    @Digits(integer = 13, fraction = 2, message = "Budget must have at most 2 decimal places")
    private BigDecimal totalBudget = BigDecimal.ZERO.setScale(2);

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public EventType getType() { return type; }
    public void setType(EventType type) { this.type = type; }

    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }

    public LocalTime getEventTime() { return eventTime; }
    public void setEventTime(LocalTime eventTime) { this.eventTime = eventTime; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getTotalBudget() { return totalBudget; }
    public void setTotalBudget(BigDecimal totalBudget) { this.totalBudget = totalBudget; }

    /**
     * Converts this web form into an immutable {@link EventRequest}.
     *
     * @return API-compatible event request
     */
    public EventRequest toRequest() {
        return new EventRequest(title, type, eventDate, eventTime, location, description, totalBudget);
    }

    /**
     * Populates a form from an existing {@link EventResponse} for editing.
     *
     * @param event existing event DTO
     * @return populated form
     */
    public static EventForm fromResponse(EventResponse event) {
        EventForm form = new EventForm();
        form.setTitle(event.title());
        form.setType(event.type());
        form.setEventDate(event.eventDate());
        form.setEventTime(event.eventTime());
        form.setLocation(event.location());
        form.setDescription(event.description());
        form.setTotalBudget(event.totalBudget());
        return form;
    }
}
