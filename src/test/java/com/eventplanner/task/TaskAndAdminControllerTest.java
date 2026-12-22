package com.eventplanner.task;

import com.eventplanner.auth.entity.Role;
import com.eventplanner.auth.entity.User;
import com.eventplanner.auth.repository.UserRepository;
import com.eventplanner.event.entity.Event;
import com.eventplanner.event.entity.EventType;
import com.eventplanner.event.repository.EventRepository;
import com.eventplanner.guest.entity.Guest;
import com.eventplanner.guest.entity.RsvpStatus;
import com.eventplanner.guest.repository.GuestRepository;
import com.eventplanner.notification.entity.Channel;
import com.eventplanner.notification.entity.NotificationLog;
import com.eventplanner.notification.entity.NotificationStatus;
import com.eventplanner.notification.repository.NotificationLogRepository;
import com.eventplanner.task.entity.Task;
import com.eventplanner.task.repository.TaskRepository;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TaskAndAdminControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private GuestRepository guestRepository;
    @Autowired private TaskRepository taskRepository;
    @Autowired private NotificationLogRepository notificationLogRepository;

    private User owner;
    private User admin;
    private Event event;
    private Task task;

    @BeforeEach
    void setUp() {
        notificationLogRepository.deleteAll();
        userRepository.deleteAll();

        owner = saveUser("owner@example.com", Role.USER);
        admin = saveUser("admin@example.com", Role.ADMIN);
        event = new Event();
        event.setOwner(owner);
        event.setTitle("Neema's wedding");
        event.setType(EventType.WEDDING);
        event.setEventDate(LocalDate.now().plusDays(30));
        event.setTotalBudget(new BigDecimal("1000.00"));
        event = eventRepository.saveAndFlush(event);

        task = new Task();
        task.setEvent(event);
        task.setTitle("Book venue");
        task = taskRepository.saveAndFlush(task);
    }

    @Test
    @WithMockUser(username = "owner@example.com")
    void taskApiSupportsCreateUpdateDeleteAndDetailPageShowsChecklist() throws Exception {
        mockMvc.perform(get("/api/events/{id}/tasks", event.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Book venue"));

        mockMvc.perform(post("/api/events/{id}/tasks", event.getId())
                        .contentType("application/json")
                        .content("{\"title\":\"Confirm caterer\",\"dueDate\":\"2030-07-01\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Confirm caterer"))
                .andExpect(jsonPath("$.completed").value(false));

        mockMvc.perform(put("/api/tasks/{id}", task.getId())
                        .contentType("application/json")
                        .content("{\"title\":\"Venue booked\",\"completed\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true));

        mockMvc.perform(get("/events/{id}", event.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Venue booked")))
                .andExpect(content().string(containsString("1 of 2 done")));

        mockMvc.perform(post("/events/{id}/tasks", event.getId())
                        .with(csrf())
                        .param("title", "Send invitations")
                        .param("dueDate", "2030-07-02"))
                .andExpect(status().is3xxRedirection());
        assertEquals(3L, taskRepository.countByEventId(event.getId()));

        mockMvc.perform(delete("/api/tasks/{id}", task.getId()))
                .andExpect(status().isNoContent());
        assertFalse(taskRepository.existsById(task.getId()));
    }

    @Test
    @WithMockUser(username = "owner@example.com")
    void taskApiHidesTasksOwnedByAnotherUser() throws Exception {
        User other = saveUser("other@example.com", Role.USER);
        Event foreignEvent = new Event();
        foreignEvent.setOwner(other);
        foreignEvent.setTitle("Other event");
        foreignEvent.setType(EventType.BIRTHDAY);
        foreignEvent.setEventDate(LocalDate.now().plusDays(5));
        foreignEvent = eventRepository.saveAndFlush(foreignEvent);
        Task foreignTask = new Task();
        foreignTask.setEvent(foreignEvent);
        foreignTask.setTitle("Foreign task");
        foreignTask = taskRepository.saveAndFlush(foreignTask);

        mockMvc.perform(get("/api/events/{id}/tasks", foreignEvent.getId()))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/tasks/{id}", foreignTask.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void adminCanManageUsersAndViewAggregateStats() throws Exception {
        Guest guest = new Guest();
        guest.setEvent(event);
        guest.setFullName("Asha Mushi");
        guest.setStatus(RsvpStatus.ATTENDING);
        guestRepository.saveAndFlush(guest);

        saveNotification(NotificationStatus.SENT);
        saveNotification(NotificationStatus.FAILED);

        mockMvc.perform(get("/api/admin/users").param("q", "owner"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].email").value("owner@example.com"));

        mockMvc.perform(patch("/api/admin/users/{id}", owner.getId())
                        .contentType("application/json")
                        .content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));
        assertFalse(userRepository.findById(owner.getId()).orElseThrow().isEnabled());

        mockMvc.perform(get("/api/admin/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.users").value(2))
                .andExpect(jsonPath("$.events").value(1))
                .andExpect(jsonPath("$.guests").value(1))
                .andExpect(jsonPath("$.rsvps").value(1))
                .andExpect(jsonPath("$.notificationsSent").value(1))
                .andExpect(jsonPath("$.notificationsFailed").value(1));

        mockMvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Administration")))
                .andExpect(content().string(containsString("owner@example.com")));

        mockMvc.perform(delete("/api/admin/users/{id}", owner.getId()))
                .andExpect(status().isNoContent());
        assertFalse(userRepository.existsById(owner.getId()));
        assertFalse(eventRepository.existsById(event.getId()));
    }

    @Test
    @WithMockUser(username = "owner@example.com")
    void nonAdminCannotOpenAdminPagesOrApi() throws Exception {
        mockMvc.perform(get("/admin")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/stats")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void adminCannotDisableTheLastActiveAdministrator() throws Exception {
        mockMvc.perform(patch("/api/admin/users/{id}", admin.getId())
                        .contentType("application/json")
                        .content("{\"enabled\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        assertTrue(userRepository.findById(admin.getId()).orElseThrow().isEnabled());
    }

    private User saveUser(String email, Role role) {
        User user = new User();
        user.setFullName(email.substring(0, email.indexOf('@')));
        user.setEmail(email);
        user.setPasswordHash("test-password-hash");
        user.setRole(role);
        return userRepository.saveAndFlush(user);
    }

    private void saveNotification(NotificationStatus status) {
        NotificationLog log = new NotificationLog();
        log.setEventId(event.getId());
        log.setChannel(Channel.EMAIL);
        log.setStatus(status);
        log.setRecipient("guest@example.com");
        notificationLogRepository.saveAndFlush(log);
    }
}
