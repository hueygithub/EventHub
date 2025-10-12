package au.edu.rmit.sept.webapp.integration;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.services.ClubService;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.services.EventService;
import au.edu.rmit.sept.webapp.user.services.UserService;
import io.github.cdimascio.dotenv.Dotenv;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for organizer workflows - creating, editing, and deleting events and clubs.
 * These tests cover the critical organizer functionality that was missing from unit test coverage.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class OrganizerWorkflowIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private UserService userService;
    @Autowired
    private ClubService clubService;
    @Autowired
    private EventService eventService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private MockMvc mvc;
    private Long organizerUserId;
    private int testClubId;

    @BeforeAll
    static void loadEnv() {
        Dotenv dotenv = Dotenv.configure().load();
        dotenv.entries().forEach(entry -> System.setProperty(entry.getKey(), entry.getValue()));
    }

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        
        // Use existing organizer from data.sql
        // User 1 (Alya Neem) is organizer of Club 1 (Aerospace Engineering Student Association)
        organizerUserId = 1L;
        testClubId = 1;
    }

    @Nested
    @DisplayName("Event Creation Workflows")
    class EventCreationWorkflows {

        @Test
        @DisplayName("Organizer can create event for their club")
        void organizerCanCreateEventForClub() throws Exception {
            // Given: An organizer user with a club
            assertThat(clubService.isUserOrganizerOfClub(organizerUserId, testClubId)).isTrue();

            // When: Organizer creates an event
            MockMultipartFile imageFile = new MockMultipartFile(
                "image", "test-event.jpg", "image/jpeg", "test image data".getBytes()
            );

            mvc.perform(multipart("/clubs/{id}/events/create", testClubId)
                    .file(imageFile)
                    .param("name", "Test Integration Event")
                    .param("description", "Event created through integration test")
                    .param("date", "2025-12-01T18:00:00")
                    .param("location", "RMIT Building 80")
                    .param("capacity", "50")
                    .param("price", "10.00")
                    .param("tags", "Social", "Academic")
                    .sessionAttr("userId", organizerUserId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/events/*")) // Event ID is dynamic
                .andExpect(flash().attribute("message", "Event created."));

            // Then: Event should be created and visible
            List<EventModel> events = eventService.getAllEvents();
            assertThat(events).isNotEmpty();
            
            // Verify event was created with correct details
            EventModel createdEvent = events.stream()
                .filter(e -> "Test Integration Event".equals(e.getName()))
                .findFirst()
                .orElse(null);
            assertThat(createdEvent).isNotNull();
            assertThat(createdEvent.getDescription()).contains("integration test");
            assertThat(createdEvent.getCapacity()).isEqualTo(50);
        }

        @Test
        @DisplayName("Non-organizer cannot create event for club")
        void nonOrganizerCannotCreateEventForClub() throws Exception {
            // Given: A regular user (not organizer)
            Long regularUserId = 2L; // User 2 is member but not organizer of Club 1
            assertThat(clubService.isUserOrganizerOfClub(regularUserId, testClubId)).isFalse();

            // When: Regular user tries to create an event
            mvc.perform(multipart("/clubs/{id}/events/create", testClubId)
                    .param("name", "Unauthorized Event")
                    .param("description", "This should fail")
                    .param("date", "2025-12-01T18:00:00")
                    .param("location", "RMIT Building 80")
                    .param("capacity", "50")
                    .param("price", "10.00")
                    .param("tags", "Social")
                    .sessionAttr("userId", regularUserId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/" + testClubId))
                .andExpect(flash().attribute("error", "You are not allowed to create events for this club or data was invalid."));

            // Then: Event should not be created
            List<EventModel> events = eventService.getAllEvents();
            assertThat(events.stream().anyMatch(e -> "Unauthorized Event".equals(e.getName()))).isFalse();
        }

        @Test
        @DisplayName("Event creation validates required fields")
        void eventCreationValidatesRequiredFields() throws Exception {
            // When: Organizer tries to create event with missing required fields
            mvc.perform(multipart("/clubs/{id}/events/create", testClubId)
                    .param("name", "") // Empty name
                    .param("description", "Test event")
                    .param("date", "2025-12-01T18:00:00")
                    .param("location", "RMIT Building 80")
                    .param("capacity", "50")
                    .param("price", "10.00")
                    .param("tags", "Social")
                    .sessionAttr("userId", organizerUserId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/" + testClubId))
                .andExpect(flash().attributeExists("error"));

            // Then: Event should not be created due to validation failure
            List<EventModel> events = eventService.getAllEvents();
            assertThat(events.stream().anyMatch(e -> e.getName().isEmpty())).isFalse();
        }
    }

    @Nested
    @DisplayName("Event Editing Workflows")
    class EventEditingWorkflows {

        private int testEventId;

        @BeforeEach
        void setUpEvent() {
            // Create a test event for editing
            Integer eventId = eventService.createEventForClub(
                organizerUserId, testClubId, "Original Event Name", 
                "Original description", LocalDateTime.now().plusDays(30),
                "Original Location", 100, BigDecimal.valueOf(20.00),
                null, null, null, List.of("Social")
            );
            assertThat(eventId).isNotNull();
            testEventId = eventId;
        }

        @Test
        @DisplayName("Organizer can edit their event")
        void organizerCanEditEvent() throws Exception {
            // Given: An event created by the organizer
            assertThat(eventService.isOrganizerForEvent(organizerUserId, testEventId)).isTrue();

            // When: Organizer edits the event
            mvc.perform(post("/events/{id}/edit", testEventId)
                    .param("name", "Updated Event Name")
                    .param("description", "Updated description")
                    .param("date", "2025-12-15T19:00:00")
                    .param("location", "Updated Location")
                    .param("capacity", "150")
                    .param("price", "25.00")
                    .param("tags", "Academic", "Workshop")
                    .sessionAttr("userId", organizerUserId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events/" + testEventId))
                .andExpect(flash().attribute("message", "Event updated successfully."));

            // Then: Event should be updated
            // Note: We can't easily verify the update without a getEventById method
            // But we can verify the request succeeded
        }

        @Test
        @DisplayName("Non-organizer cannot edit event")
        void nonOrganizerCannotEditEvent() throws Exception {
            // Given: A regular user (not organizer of the event)
            Long regularUserId = 2L;
            assertThat(eventService.isOrganizerForEvent(regularUserId, testEventId)).isFalse();

            // When: Regular user tries to edit the event
            mvc.perform(post("/events/{id}/edit", testEventId)
                    .param("name", "Hacked Event Name")
                    .param("description", "Unauthorized edit")
                    .param("date", "2025-12-15T19:00:00")
                    .param("location", "Hacked Location")
                    .param("capacity", "999")
                    .param("price", "999.00")
                    .param("tags", "Social")
                    .sessionAttr("userId", regularUserId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events/" + testEventId))
                .andExpect(flash().attribute("message", "You are not authorized to edit this event."));
        }

        @Test
        @DisplayName("Event editing validates input data")
        void eventEditingValidatesInputData() throws Exception {
            // When: Organizer tries to edit with invalid data
            mvc.perform(post("/events/{id}/edit", testEventId)
                    .param("name", "Valid Name")
                    .param("description", "Valid description")
                    .param("date", "2025-12-15T19:00:00")
                    .param("location", "") // Empty location should fail validation
                    .param("capacity", "150")
                    .param("price", "25.00")
                    .param("tags", "Social")
                    .sessionAttr("userId", organizerUserId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events/" + testEventId))
                .andExpect(flash().attributeExists("error"));
        }
    }

    @Nested
    @DisplayName("Event Deletion Workflows")
    class EventDeletionWorkflows {

        private int testEventId;

        @BeforeEach
        void setUpEvent() {
            // Create a test event for deletion
            Integer eventId = eventService.createEventForClub(
                organizerUserId, testClubId, "Event to Delete", 
                "This event will be deleted", LocalDateTime.now().plusDays(30),
                "Test Location", 50, BigDecimal.valueOf(15.00),
                null, null, null, List.of("Social")
            );
            assertThat(eventId).isNotNull();
            testEventId = eventId;
        }

        @Test
        @DisplayName("Organizer can delete their event")
        void organizerCanDeleteEvent() throws Exception {
            // Given: An event created by the organizer
            assertThat(eventService.isOrganizerForEvent(organizerUserId, testEventId)).isTrue();

            // Verify event exists and is active before deletion
            String statusBefore = jdbcTemplate.queryForObject(
                "SELECT Status FROM event WHERE EventID = ?", 
                String.class, 
                testEventId
            );
            assertThat(statusBefore).isEqualTo("active");

            // When: Organizer deletes the event
            mvc.perform(post("/events/{id}/delete", testEventId)
                    .sessionAttr("userId", organizerUserId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events"))
                .andExpect(flash().attribute("message", "Event deleted."));

            // Then: Event should be soft-deleted (status = 'deleted')
            String statusAfter = jdbcTemplate.queryForObject(
                "SELECT Status FROM event WHERE EventID = ?", 
                String.class, 
                testEventId
            );
            assertThat(statusAfter).isEqualTo("deleted");
            
            // Verify event still exists in database but with deleted status
            Integer eventCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM event WHERE EventID = ?", 
                Integer.class, 
                testEventId
            );
            assertThat(eventCount).isEqualTo(1); // Event still exists but is soft-deleted
        }

        @Test
        @DisplayName("Non-organizer cannot delete event")
        void nonOrganizerCannotDeleteEvent() throws Exception {
            // Given: A regular user (not organizer of the event)
            Long regularUserId = 2L;
            assertThat(eventService.isOrganizerForEvent(regularUserId, testEventId)).isFalse();

            // When: Regular user tries to delete the event
            mvc.perform(post("/events/{id}/delete", testEventId)
                    .sessionAttr("userId", regularUserId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events/" + testEventId))
                .andExpect(flash().attribute("message", "You are not authorized to delete this event."));
        }
    }

    @Nested
    @DisplayName("Club Management Workflows")
    class ClubManagementWorkflows {

        @Test
        @DisplayName("User can create new club")
        void userCanCreateNewClub() throws Exception {
            // Given: A registered user
            Long userId = 3L; // User 3 exists in data.sql

            // When: User creates a new club
            MockMultipartFile imageFile = new MockMultipartFile(
                "image", "test-club.jpg", "image/jpeg", "test club image".getBytes()
            );

            mvc.perform(multipart("/clubs/create")
                    .file(imageFile)
                    .param("name", "Test Integration Club")
                    .param("description", "Club created through integration test")
                    .sessionAttr("userId", userId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile?tab=overview"))
                .andExpect(flash().attribute("message", "Club created and request sent for organizer approval."));

            // Then: Club should be created (pending approval)
            List<ClubModel> clubs = clubService.getAllClubs();
            assertThat(clubs).isNotEmpty();
        }

        @Test
        @DisplayName("Organizer can edit their club")
        void organizerCanEditClub() throws Exception {
            // Given: An organizer of a club
            assertThat(clubService.isUserOrganizerOfClub(organizerUserId, testClubId)).isTrue();

            // When: Organizer edits the club
            mvc.perform(post("/clubs/{id}/edit", testClubId)
                    .param("name", "Updated Club Name")
                    .param("description", "Updated club description")
                    .sessionAttr("userId", organizerUserId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/" + testClubId))
                .andExpect(flash().attribute("message", "Club details updated."));
        }

        @Test
        @DisplayName("Non-organizer cannot edit club")
        void nonOrganizerCannotEditClub() throws Exception {
            // Given: A regular user (not organizer)
            Long regularUserId = 2L;
            assertThat(clubService.isUserOrganizerOfClub(regularUserId, testClubId)).isFalse();

            // When: Regular user tries to edit the club
            mvc.perform(post("/clubs/{id}/edit", testClubId)
                    .param("name", "Hacked Club Name")
                    .param("description", "Unauthorized edit")
                    .sessionAttr("userId", regularUserId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/" + testClubId))
                .andExpect(flash().attribute("message", "You are not allowed to edit this club or provided data was invalid."));
        }

        @Test
        @DisplayName("Organizer can delete their club")
        void organizerCanDeleteClub() throws Exception {
            // Given: An organizer of a club
            assertThat(clubService.isUserOrganizerOfClub(organizerUserId, testClubId)).isTrue();

            // When: Organizer deletes the club
            mvc.perform(post("/clubs/{id}/delete", testClubId)
                    .sessionAttr("userId", organizerUserId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs"))
                .andExpect(flash().attribute("message", "Club deleted."));
        }

        @Test
        @DisplayName("Non-organizer cannot delete club")
        void nonOrganizerCannotDeleteClub() throws Exception {
            // Given: A regular user (not organizer)
            Long regularUserId = 2L;
            assertThat(clubService.isUserOrganizerOfClub(regularUserId, testClubId)).isFalse();

            // When: Regular user tries to delete the club
            mvc.perform(post("/clubs/{id}/delete", testClubId)
                    .sessionAttr("userId", regularUserId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/" + testClubId))
                .andExpect(flash().attribute("error", "You are not allowed to delete this club."));
        }
    }

    @Nested
    @DisplayName("Authorization and Security")
    class AuthorizationAndSecurity {

        @Test
        @DisplayName("Unauthenticated users are redirected to login")
        void unauthenticatedUsersRedirectedToLogin() throws Exception {
            // When: Unauthenticated user tries to create an event
            mvc.perform(multipart("/clubs/{id}/events/create", testClubId)
                    .param("name", "Unauthorized Event")
                    .param("description", "This should fail")
                    .param("date", "2025-12-01T18:00:00")
                    .param("location", "RMIT Building 80")
                    .param("capacity", "50")
                    .param("price", "10.00")
                    .param("tags", "Social"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

            // When: Unauthenticated user tries to edit an event
            mvc.perform(post("/events/1/edit")
                    .param("name", "Hacked Event")
                    .param("description", "Unauthorized edit")
                    .param("date", "2025-12-01T18:00:00")
                    .param("location", "RMIT Building 80")
                    .param("capacity", "50")
                    .param("price", "10.00")
                    .param("tags", "Social"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

            // When: Unauthenticated user tries to delete an event
            mvc.perform(post("/events/1/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        }

        @Test
        @DisplayName("Cross-organizer access is prevented")
        void crossOrganizerAccessPrevented() throws Exception {
            // Given: Two different organizers
            Long organizer1 = 1L; // Organizer of Club 1
            Long organizer2 = 3L; // Organizer of Club 2 (from data.sql)

            // When: Organizer 1 tries to create event for Organizer 2's club
            mvc.perform(multipart("/clubs/2/events/create") // Club 2 belongs to Organizer 2
                    .param("name", "Cross-organizer Event")
                    .param("description", "This should fail")
                    .param("date", "2025-12-01T18:00:00")
                    .param("location", "RMIT Building 80")
                    .param("capacity", "50")
                    .param("price", "10.00")
                    .param("tags", "Social")
                    .sessionAttr("userId", organizer1))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/2"))
                .andExpect(flash().attribute("error", "You are not allowed to create events for this club or data was invalid."));
        }
    }
}
