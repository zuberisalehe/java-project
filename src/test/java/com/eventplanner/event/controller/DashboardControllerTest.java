package com.eventplanner.event.controller;

import com.eventplanner.auth.entity.Role;
import com.eventplanner.auth.entity.User;
import com.eventplanner.auth.repository.UserRepository;
import com.eventplanner.budget.entity.BudgetItem;
import com.eventplanner.budget.entity.ExpenseCategory;
import com.eventplanner.budget.repository.BudgetItemRepository;
import com.eventplanner.event.entity.Event;
import com.eventplanner.event.entity.EventType;
import com.eventplanner.event.repository.EventRepository;
import com.eventplanner.guest.entity.Guest;
import com.eventplanner.guest.entity.RsvpStatus;
import com.eventplanner.guest.repository.GuestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DashboardControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private BudgetItemRepository budgetItemRepository;
    @Autowired private GuestRepository guestRepository;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();

        User owner = new User();
        owner.setFullName("Neema Mushi");
        owner.setEmail("neema@example.com");
        owner.setPasswordHash("hashed");
        owner.setRole(Role.USER);
        owner.setEnabled(true);
        owner = userRepository.saveAndFlush(owner);

        Event event = new Event();
        event.setOwner(owner);
        event.setTitle("Harusi ya Neema");
        event.setType(EventType.WEDDING);
        event.setEventDate(LocalDate.now().plusDays(10));
        event.setLocation("Mlimani City");
        event.setTotalBudget(new BigDecimal("1000000.00"));
        event = eventRepository.saveAndFlush(event);

        BudgetItem item = new BudgetItem();
        item.setEvent(event);
        item.setItemName("Hall deposit");
        item.setCategory(ExpenseCategory.VENUE);
        item.setCost(new BigDecimal("400000.00"));
        budgetItemRepository.saveAndFlush(item);

        Guest guest = new Guest();
        guest.setEvent(event);
        guest.setFullName("Mzee Juma");
        guest.setPhone("+255712345678");
        guest.setStatus(RsvpStatus.ATTENDING);
        guest.setPartySize(2);
        guestRepository.saveAndFlush(guest);
    }

    @Test
    @WithMockUser(username = "neema@example.com")
    void dashboardRendersAnalyticsChartsAndEventCards() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("stats", "analytics", "events"))
                .andExpect(content().string(containsString("Neema Mushi")))
                .andExpect(content().string(containsString("Harusi ya Neema")))
                .andExpect(content().string(containsString("Budget Breakdown")))
                .andExpect(content().string(containsString("Guest &amp; Task Pulse")));
    }
}
