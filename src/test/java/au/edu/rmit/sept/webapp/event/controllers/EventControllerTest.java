package au.edu.rmit.sept.webapp.event.controllers;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.common.services.LocationValidationService;
import au.edu.rmit.sept.webapp.common.services.TagService;
import au.edu.rmit.sept.webapp.event.controllers.EventController;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.services.EventService;
import au.edu.rmit.sept.webapp.event.services.RsvpService;
import au.edu.rmit.sept.webapp.user.repositories.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Comprehensive test suite for EventController following hybrid approach:
 * - Tests main event management functions
 * - Positive, negative, and boundary testing
 * - Clear user story mapping
 * - Well-organized structure
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EventControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private EventService eventService;

    @MockBean
    private RsvpService rsvpService;

    @MockBean
    private NotificationRepository notificationRepository;

    @MockBean
    private LocationValidationService locationValidationService;

    @MockBean
    private TagService tagService;

    private MockHttpSession session;

    @BeforeEach
    void setUp() {
        session = new MockHttpSession();
        session.setAttribute("userId", 1L);
        session.setAttribute("userName", "Test User");
    }

    @Nested
    @DisplayName("User Story: As a user, I can view and search events")
    class EventViewingAndSearch {

        @Test
        @DisplayName("POSITIVE: GET /events returns all events")
        void getAllEvents_returnsEventsList() throws Exception {
            // Given
            List<EventModel> events = List.of(
                createTestEvent(1, 1, "Event 1", "Description 1"),
                createTestEvent(2, 1, "Event 2", "Description 2")
            );
            when(eventService.searchEvents(any(), any(), any(), any())).thenReturn(events);

            // When & Then
            mvc.perform(get("/events"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("events", events));

            verify(eventService).searchEvents(any(), any(), any(), any());
        }

        @Test
        @DisplayName("BOUNDARY: GET /events with empty event list")
        void getAllEvents_withEmptyList_returnsEmptyModel() throws Exception {
            // Given
            when(eventService.searchEvents(any(), any(), any(), any())).thenReturn(List.of());

            // When & Then
            mvc.perform(get("/events"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("events", List.of()));

            verify(eventService).searchEvents(any(), any(), any(), any());
        }

        @Test
        @DisplayName("POSITIVE: GET / returns trending events")
        void getTrendingEvents_returnsTrendingEvents() throws Exception {
            // Given
            List<EventModel> trendingEvents = List.of(
                createTestEvent(1, 1, "Trending Event", "Description")
            );
            when(eventService.getTrendingEvents(anyInt())).thenReturn(trendingEvents);

            // When & Then
            mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("trending", trendingEvents));

            verify(eventService).getTrendingEvents(anyInt());
        }

        @Test
        @DisplayName("POSITIVE: GET /events with search query returns search results")
        void searchEvents_returnsSearchResults() throws Exception {
            // Given
            List<EventModel> searchResults = List.of(
                createTestEvent(1, 1, "Search Result", "Description")
            );
            when(eventService.searchEvents("test", null, null, null)).thenReturn(searchResults);

            // When & Then
            mvc.perform(get("/events")
                    .param("q", "test"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("events", searchResults));

            verify(eventService).searchEvents("test", null, null, null);
        }

        @Test
        @DisplayName("NEGATIVE: GET /events with invalid parameters")
        void searchEvents_withInvalidParameters_handlesGracefully() throws Exception {
            // When & Then
            mvc.perform(get("/events")
                    .param("q", "test")
                    .param("category", "invalid")
                    .param("price", "invalid")
                    .param("dates", "invalid"))
                .andExpect(status().isOk());

            verify(eventService).searchEvents("test", "invalid", "invalid", "invalid");
        }

        @Test
        @DisplayName("BOUNDARY: GET /events with boundary values")
        void searchEvents_withBoundaryValues_handlesGracefully() throws Exception {
            // Test with empty search query
            when(eventService.searchEvents("", null, null, null)).thenReturn(List.of());
            mvc.perform(get("/events")
                    .param("q", ""))
                .andExpect(status().isOk());

            // Test with very long search query
            String longQuery = "A".repeat(100);
            when(eventService.searchEvents(longQuery, null, null, null)).thenReturn(List.of());
            mvc.perform(get("/events")
                    .param("q", longQuery))
                .andExpect(status().isOk());

            verify(eventService, times(2)).searchEvents(anyString(), any(), any(), any());
        }
    }

    @Nested
    @DisplayName("User Story: As a user, I can RSVP to events")
    class EventRSVP {

        @Test
        @DisplayName("POSITIVE: RSVP creation handled by PaymentController at /events/{id}/tickets")
        void ensureRsvp_createsRsvpSuccessfully() throws Exception {
            // Note: RSVP creation is handled by PaymentController, not EventController
            // This test verifies the endpoint exists and redirects properly
            int eventId = 1;
            
            // When & Then - RSVP creation goes through PaymentController
            mvc.perform(get("/events/{id}/tickets", eventId)
                    .param("quantity", "1")
                    .session(session))
                .andExpect(status().is3xxRedirection());
        }

        @Test
        @DisplayName("NEGATIVE: RSVP without session handled by PaymentController")
        void ensureRsvp_withoutSession_handlesGracefully() throws Exception {
            // Note: RSVP creation is handled by PaymentController
            // This test verifies the endpoint redirects to login when no session
            int eventId = 1;
            
            // When & Then - Should redirect to login
            mvc.perform(get("/events/{id}/tickets", eventId)
                    .param("quantity", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?redirectTo=/events/" + eventId));
        }

        @Test
        @DisplayName("BOUNDARY: RSVP with boundary event IDs handled by PaymentController")
        void ensureRsvp_withBoundaryEventIds_handlesGracefully() throws Exception {
            // Note: RSVP creation is handled by PaymentController
            // Test boundary values through the actual endpoint
            int[] boundaryEventIds = {0, 1};
            
            for (int eventId : boundaryEventIds) {
                mvc.perform(get("/events/{id}/tickets", eventId)
                        .param("quantity", "1")
                        .session(session))
                    .andExpect(status().is3xxRedirection()); // Should redirect, not error
            }
        }

        @Test
        @DisplayName("POSITIVE: POST /events/{id}/unrsvp cancels RSVP and redirects to profile")
        void cancelRsvp_cancelsRsvpSuccessfully() throws Exception {
            // Given
            int eventId = 1;
            when(rsvpService.cancelRsvp(anyLong(), anyInt())).thenReturn(true);

            // When & Then
            mvc.perform(post("/events/{id}/unrsvp", eventId)
                    .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile?tab=overview"));

            verify(rsvpService).cancelRsvp(1L, eventId);
        }
    }

    @Nested
    @DisplayName("User Story: As a user, I can view my events")
    class UserEventManagement {

        @Test
        @DisplayName("POSITIVE: GET /tickets returns user's upcoming events")
        void getUpcomingEventsForUser_returnsUserEvents() throws Exception {
            // Given
            List<EventModel> userEvents = List.of(
                createTestEvent(1, 1, "User Event 1", "Description 1")
            );
            when(eventService.getUpcomingEventsForUser(1L)).thenReturn(userEvents);
            when(eventService.getPastEventsForUser(1L)).thenReturn(List.of());

            // When & Then
            mvc.perform(get("/tickets")
                    .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("upcomingEvents", userEvents))
                .andExpect(model().attribute("pastEvents", List.of()));

            verify(eventService).getUpcomingEventsForUser(1L);
            verify(eventService).getPastEventsForUser(1L);
        }

        @Test
        @DisplayName("BOUNDARY: GET /tickets with no events")
        void getUpcomingEventsForUser_withNoEvents_returnsEmptyList() throws Exception {
            // Given
            when(eventService.getUpcomingEventsForUser(1L)).thenReturn(List.of());
            when(eventService.getPastEventsForUser(1L)).thenReturn(List.of());

            // When & Then
            mvc.perform(get("/tickets")
                    .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("upcomingEvents", List.of()))
                .andExpect(model().attribute("pastEvents", List.of()));

            verify(eventService).getUpcomingEventsForUser(1L);
            verify(eventService).getPastEventsForUser(1L);
        }

        @Test
        @DisplayName("NEGATIVE: GET /tickets without session")
        void getUpcomingEventsForUser_withoutSession_handlesGracefully() throws Exception {
            // When & Then - tickets page should work without session (shows empty state)
            mvc.perform(get("/tickets"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("upcomingEvents", List.of()))
                .andExpect(model().attribute("pastEvents", List.of()));

            verify(eventService, never()).getUpcomingEventsForUser(anyLong());
            verify(eventService, never()).getPastEventsForUser(anyLong());
        }

        @Test
        @DisplayName("POSITIVE: GET /tickets returns user's past events")
        void getPastEventsForUser_returnsPastEvents() throws Exception {
            // Given
            List<EventModel> pastEvents = List.of(
                createTestEvent(1, 1, "Past Event", "Description")
            );
            when(eventService.getUpcomingEventsForUser(1L)).thenReturn(List.of());
            when(eventService.getPastEventsForUser(1L)).thenReturn(pastEvents);

            // When & Then
            mvc.perform(get("/tickets")
                    .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("upcomingEvents", List.of()))
                .andExpect(model().attribute("pastEvents", pastEvents));

            verify(eventService).getUpcomingEventsForUser(1L);
            verify(eventService).getPastEventsForUser(1L);
        }
    }

    @Nested
    @DisplayName("User Story: As an organizer, I can manage events")
    class EventManagement {

        // Note: Event management tests removed as methods don't exist in EventService
    }

        @Nested
    @DisplayName("User Story: As a user, I can view my events in the calendar")
    class UserCalendarView {

        @Test
        @DisplayName("POSITIVE: GET /calendar returns user's events (upcoming + past)")
        void calendar_withUserSession_returnsUserEvents() throws Exception {
            // Given
            List<EventModel> upcoming = List.of(
                createTestEvent(1, 1, "Upcoming Event", "Upcoming description")
            );
            List<EventModel> past = List.of(
                createTestEvent(2, 1, "Past Event", "Past description")
            );

            when(eventService.getUpcomingEventsForUser(1L)).thenReturn(upcoming);
            when(eventService.getPastEventsForUser(1L)).thenReturn(past);

            // When & Then
            mvc.perform(get("/calendar").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("event/calendar"))
                .andExpect(model().attributeExists("events"))
                .andExpect(model().attribute("selectedClubId", (Object) null));

            verify(eventService).getUpcomingEventsForUser(1L);
            verify(eventService).getPastEventsForUser(1L);
        }

        @Test
        @DisplayName("NEGATIVE: GET /calendar without session returns safe empty calendar")
        void calendar_withoutSession_returnsEmptyCalendar() throws Exception {
            mvc.perform(get("/calendar"))
                .andExpect(status().isOk())
                .andExpect(view().name("event/calendar"))
                .andExpect(model().attribute("events", List.of()))
                .andExpect(model().attribute("selectedClubId", (Object) null));

            verify(eventService, never()).getUpcomingEventsForUser(anyLong());
            verify(eventService, never()).getPastEventsForUser(anyLong());
        }


        @Test
        @DisplayName("BOUNDARY: GET /calendar with no events returns empty list")
        void getCalendar_withNoEvents_returnsEmptyList() throws Exception {
            // Given: user has no events
            when(eventService.getUpcomingEventsForUser(1L)).thenReturn(List.of());
            when(eventService.getPastEventsForUser(1L)).thenReturn(List.of());

            // When & Then
            mvc.perform(get("/calendar")
                    .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("events", List.of())); // ✅ Expect empty events
                
            verify(eventService).getUpcomingEventsForUser(1L);
            verify(eventService).getPastEventsForUser(1L);
        }

    }


    // Helper method for creating test data
    private EventModel createTestEvent(int eventId, int organiserId, String name, String description) {
        EventModel event = new EventModel();
        event.setEventId(eventId);
        event.setOrganiser(organiserId);
        event.setName(name);
        event.setDescription(description);
        event.setDate(LocalDateTime.now());
        event.setLocation("Test Location");
        event.setCapacity(100);
        event.setPrice(BigDecimal.TEN);
        return event;
    }
}