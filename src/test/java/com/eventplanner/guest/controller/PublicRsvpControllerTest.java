package com.eventplanner.guest.controller;

import com.eventplanner.auth.entity.Role;
import com.eventplanner.auth.entity.User;
import com.eventplanner.auth.repository.UserRepository;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PublicRsvpControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private EventRepository eventRepository;
    @Autowired
    private GuestRepository guestRepository;

    private Guest guest;
    private Event event;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        User owner = new User();
        owner.setFullName("Event Owner");
        owner.setEmail("owner@example.com");
        owner.setPasswordHash("test-password-hash");
        owner.setRole(Role.USER);
        owner = userRepository.saveAndFlush(owner);

        event = new Event();
        event.setOwner(owner);
        event.setTitle("Neema's wedding");
        event.setType(EventType.WEDDING);
        event.setEventDate(LocalDate.now().plusDays(30));
        event.setTotalBudget(new BigDecimal("1000.00"));
        event.setCurrency("TZS");
        event = eventRepository.saveAndFlush(event);

        guest = new Guest();
        guest.setEvent(event);
        guest.setFullName("Asha Mushi");
        guest.setStatus(RsvpStatus.PENDING);
        guest.setPartySize(1);
        guest = guestRepository.saveAndFlush(guest);
    }

    @Test
    void publicInvitationRendersAndAcceptsRsvpWithoutLogin() throws Exception {
        mockMvc.perform(get("/rsvp/{token}", guest.getRsvpToken()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Asha Mushi")))
                .andExpect(content().string(containsString("Submit RSVP")));

        mockMvc.perform(post("/rsvp/{token}", guest.getRsvpToken())
                        .with(csrf())
                        .param("status", "ATTENDING")
                        .param("partySize", "2")
                        .param("message", "See you there"))
                .andExpect(status().is3xxRedirection());

        Guest updated = guestRepository.findByRsvpToken(guest.getRsvpToken()).orElseThrow();
        assertEquals(RsvpStatus.ATTENDING, updated.getStatus());
        assertEquals(2, updated.getPartySize());
        assertEquals("See you there", updated.getRsvpMessage());
    }

    @Test
    @WithMockUser(username = "owner@example.com")
    void guestManagementTabRendersAndLanguageSelectionPreservesCurrentPage() throws Exception {
        mockMvc.perform(get("/events/{id}?tab=guests&lang=sw", event.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Guest list &amp; RSVPs")))
                .andExpect(content().string(containsString("Asha Mushi")))
                .andExpect(content().string(containsString("Matukio")))
                .andExpect(content().string(containsString(
                        "href=\"/events/" + event.getId() + "?lang=sw\"")));
    }

    @Test
    void publicRsvpApiReturnsInvitationWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/public/rsvp/{token}", guest.getRsvpToken()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Asha Mushi")))
                .andExpect(content().string(containsString("Neema")));
    }

    @Test
    void publicInvitationUsesSwahiliForSelectedLocale() throws Exception {
        mockMvc.perform(get("/rsvp/{token}?lang=sw", guest.getRsvpToken()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Je, utahudhuria?")))
                .andExpect(content().string(containsString("Tuma jibu")));
    }

    @Test
    @WithMockUser(username = "owner@example.com")
    void guestApiCapsPageSizeAndPaginatesOneThousandRows() throws Exception {
        List<Guest> guests = new ArrayList<>();
        for (int i = 0; i < 1_000; i++) {
            Guest next = new Guest();
            next.setEvent(event);
            next.setFullName("Guest " + i);
            next.setStatus(RsvpStatus.PENDING);
            next.setPartySize(1);
            guests.add(next);
        }
        guestRepository.saveAll(guests);

        mockMvc.perform(get("/api/events/{id}/guests", event.getId())
                        .param("page", "0")
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(50))
                .andExpect(jsonPath("$.totalElements").value(1_001))
                .andExpect(jsonPath("$.content.length()").value(50));
    }
}
