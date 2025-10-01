// src/test/java/au/edu/rmit/sept/webapp/event/controllers/EventControllerTest.java
package au.edu.rmit.sept.webapp.event.controllers;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.common.services.LocationValidationService;
import au.edu.rmit.sept.webapp.common.services.TagService;
import au.edu.rmit.sept.webapp.event.models.EventDetailVM;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.models.EventStatusModel;
import au.edu.rmit.sept.webapp.event.models.EventSuggestDTO;
import au.edu.rmit.sept.webapp.event.services.EventService;
import au.edu.rmit.sept.webapp.event.services.RsvpService;
import au.edu.rmit.sept.webapp.user.repositories.NotificationRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

@WebMvcTest(
        controllers = EventController.class,
        excludeFilters = {
                @ComponentScan.Filter(
                        type = FilterType.ASSIGNABLE_TYPE,
                        classes = {
                                au.edu.rmit.sept.webapp.common.GlobalControllerAdvice.class,
                                au.edu.rmit.sept.webapp.common.models.NavbarModelAdvice.class
                        })
        }
)
class EventControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean private EventService service;
    @MockBean private RsvpService rsvpService;
    @MockBean private TagService tagService;
    @MockBean private LocationValidationService locationValidationService;
    // Optional bean in controller; we mock it so we can verify on happy paths
    @MockBean private NotificationRepository notificationRepository;

    /* ------------------------------- helpers ------------------------------- */

    private static EventModel event(int id, String name) {
        EventModel e = new EventModel();
        e.setEventId(id);
        e.setName(name);
        e.setOrganiser(1);
        e.setDate(LocalDateTime.of(2025, 10, 5, 12, 0));
        e.setLocation("Campus");
        e.setCapacity(100);
        e.setPrice(BigDecimal.ZERO);
        e.setStatus(EventStatusModel.ACTIVE);
        return e;
    }

    private static ClubModel club(int id, String name) {
        ClubModel c = new ClubModel();
        c.setClubId(id);
        c.setName(name);
        c.setDescription("desc");
        return c;
    }

    private static MockHttpSession sessionWithUser(long userId) {
        MockHttpSession s = new MockHttpSession();
        s.setAttribute("userId", userId);
        s.setAttribute("userName", "Alya");
        s.setAttribute("userImage", "/img.png");
        s.setAttribute("email", "aly@example.com");
        return s;
    }

    /* ------------------------------- landing ------------------------------- */

    @Test
    @DisplayName("GET / -> shows trending events and eventClubs; if logged-in, adds organisedEventIds")
    void landing_ok() throws Exception {
        var e1 = event(1, "Hackathon");
        var e2 = event(2, "Trivia");
        when(service.getTrendingEvents(9)).thenReturn(List.of(e1, e2));
        when(service.findOrganizedEventIds(1L, List.of(1, 2))).thenReturn(List.of(2));
        when(service.getPrimaryClubForEvent(1)).thenReturn(club(10, "AESA"));
        when(service.getPrimaryClubForEvent(2)).thenReturn(club(16, "RMIT Official"));

        mvc.perform(get("/").session(sessionWithUser(1L)))
                .andExpect(status().isOk())
                .andExpect(view().name("landing/landing"))
                .andExpect(model().attributeExists("trending"))
                .andExpect(model().attributeExists("eventClubs"))
                .andExpect(model().attributeExists("organisedEventIds"));

        verify(service).getTrendingEvents(9);
        verify(service).findOrganizedEventIds(1L, List.of(1, 2));
        verify(service, times(2)).getPrimaryClubForEvent(anyInt());
        verifyNoMoreInteractions(service);
    }

    /* ------------------------------- list/search ------------------------------- */

    @Test
    @DisplayName("GET /events -> lists events, highlighted, preserves filters, and badges organiser events")
    void listEvents_ok() throws Exception {
        var e1 = event(1, "Hackathon");
        var e2 = event(2, "Trivia");

        when(service.getHighlightedEvents(1, 5)).thenReturn(List.of(e2));
        // IMPORTANT: return a MUTABLE list because the controller sorts in-place
        when(service.searchEvents("ha", "Tech", "free", "week"))
                .thenReturn(new ArrayList<>(List.of(e1, e2)));
        when(service.findOrganizedEventIds(1L, List.of(1, 2))).thenReturn(List.of(1));
        when(service.getPrimaryClubForEvent(anyInt())).thenReturn(club(16, "RMIT Official"));

        mvc.perform(get("/events")
                        .param("q", "ha")
                        .param("category", "Tech")
                        .param("price", "free")
                        .param("dates", "week")
                        .session(sessionWithUser(1L)))
                .andExpect(status().isOk())
                .andExpect(view().name("event/event"))
                .andExpect(model().attributeExists("highlighted", "events", "organisedEventIds", "eventClubs"))
                .andExpect(model().attribute("q", "ha"))
                .andExpect(model().attribute("category", "Tech"))
                .andExpect(model().attribute("price", "free"))
                .andExpect(model().attribute("dates", "week"));

        verify(service).getHighlightedEvents(1, 5);
        verify(service).searchEvents("ha", "Tech", "free", "week");
        verify(service).findOrganizedEventIds(1L, List.of(1,2));
        verify(service, atLeastOnce()).getPrimaryClubForEvent(anyInt());
        verifyNoMoreInteractions(service);
    }

    /* ------------------------------- event detail ------------------------------- */

    @Test
    @DisplayName("GET /events/{id} -> populates VM, rsvp flag, organiser flag, share fields and allTags")
    void eventDetail_ok() throws Exception {
        var e = event(10, "RUSU End of Sem");
        var vm = new EventDetailVM();
        vm.setEvent(e);
        when(service.getEventDetail(10)).thenReturn(vm);
        when(rsvpService.isRsvp(1L, 10)).thenReturn(true);
        when(service.isOrganizerForEvent(1L, 10)).thenReturn(true);
        when(tagService.getAllForNavbar()).thenReturn(List.of("Music","Tech"));

        mvc.perform(get("/events/10").session(sessionWithUser(1L)))
                .andExpect(status().isOk())
                .andExpect(view().name("event/detail"))
                .andExpect(model().attributeExists("vm", "isOrganizer", "shareUrl", "shareText", "shareUrlEnc", "shareTextEnc", "searchContext", "allTags"));

        // rsvp flag is set directly on vm.event by controller
        assertThat(vm.getEvent().getUserRsvped()).isTrue();

        verify(service).getEventDetail(10);
        verify(rsvpService).isRsvp(1L, 10);
        verify(service).isOrganizerForEvent(1L, 10);
        verify(tagService).getAllForNavbar();
    }

    /* ------------------------------- suggest API ------------------------------- */

    @Test
    @DisplayName("GET /api/events/suggest -> returns mapped DTOs")
    void suggest_ok() throws Exception {
        when(service.searchEvents("ha", 6)).thenReturn(List.of(event(1,"Hackathon"), event(2,"Trivia Night")));

        mvc.perform(get("/api/events/suggest").param("q","ha"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Hackathon"))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].name").value("Trivia Night"));

        verify(service).searchEvents("ha", 6);
    }

    /* ------------------------------- unrsvp ------------------------------- */

    @Test
    @DisplayName("POST /events/{id}/unrsvp -> cancels, creates notification, flashes message, redirects")
    void unrsvp_createsNotification() throws Exception {
        when(rsvpService.cancelRsvp(1L, 10)).thenReturn(true);

        var vm = new EventDetailVM();
        var e = event(10, "Big Party");
        vm.setEvent(e);
        when(service.getEventDetail(10)).thenReturn(vm);

        mvc.perform(post("/events/10/unrsvp").session(sessionWithUser(1L)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile?tab=overview"))
                .andExpect(flash().attribute("message", "Your RSVP for 'Big Party' was cancelled."));

        verify(rsvpService).cancelRsvp(1L, 10);
        verify(service).getEventDetail(10);
        verify(notificationRepository).create(eq("rsvp_cancelled"), contains("cancelled"), eq(1L));
    }

    @Test
    @DisplayName("POST /events/{id}/unrsvp -> with no session user, does nothing and redirects")
    void unrsvp_noSessionUser() throws Exception {
        mvc.perform(post("/events/10/unrsvp"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile?tab=overview"));

        verifyNoInteractions(rsvpService, service, notificationRepository);
    }

    /* ------------------------------- edit event ------------------------------- */

    @Test
    @DisplayName("POST /events/{id}/edit -> happy path updates event & tags, flashes success")
    void editEvent_happyPath() throws Exception {
        when(locationValidationService.isValidLocation("Campus")).thenReturn(true);
        when(service.updateEventDetails(eq(1L), eq(10), anyString(), any(), any(), anyString(), anyInt(), any())).thenReturn(true);

        mvc.perform(post("/events/10/edit")
                        .session(sessionWithUser(1L))
                        .param("name","New Name")
                        .param("description","Desc")
                        .param("date","2025-10-05T12:00:00")
                        .param("location"," Campus ")
                        .param("capacity","200")
                        .param("price","0.00")
                        .param("tags","Music","Tech"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events/10"))
                .andExpect(flash().attribute("message", "Event updated successfully."));

        // tags cleaned and passed through
        verify(service).replaceEventTags(eq(1L), eq(10), argThat(list -> list.containsAll(List.of("Music","Tech"))));
    }

    @Test
    @DisplayName("POST /events/{id}/edit -> invalid location -> flashes error")
    void editEvent_invalidLocation() throws Exception {
        mvc.perform(post("/events/10/edit")
                        .session(sessionWithUser(1L))
                        .param("name","X")
                        .param("date","2025-10-05T12:00:00")
                        .param("location","   ")
                        .param("capacity","100")
                        .param("price","0.00")
                        .param("tags","Music"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events/10"))
                .andExpect(flash().attribute("message", "Invalid location. Please enter a location up to 200 characters."));

        verifyNoInteractions(locationValidationService, service);
    }

    @Test
    @DisplayName("POST /events/{id}/edit -> invalid capacity -> flashes error")
    void editEvent_invalidCapacity() throws Exception {
        mvc.perform(post("/events/10/edit")
                        .session(sessionWithUser(1L))
                        .param("name","X")
                        .param("date","2025-10-05T12:00:00")
                        .param("location","Campus")
                        .param("capacity","-1")
                        .param("price","0.00")
                        .param("tags","Music"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events/10"))
                .andExpect(flash().attribute("message", "Capacity must be zero or greater."));
    }

    @Test
    @DisplayName("POST /events/{id}/edit -> invalid price -> flashes error")
    void editEvent_invalidPrice() throws Exception {
        mvc.perform(post("/events/10/edit")
                        .session(sessionWithUser(1L))
                        .param("name","X")
                        .param("date","2025-10-05T12:00:00")
                        .param("location","Campus")
                        .param("capacity","100")
                        .param("price","-1")
                        .param("tags","Music"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events/10"))
                .andExpect(flash().attribute("message", "Price is required and must be zero or more."));
    }

    @Test
    @DisplayName("POST /events/{id}/edit -> geo validation fails -> flashes error")
    void editEvent_geoInvalid() throws Exception {
        when(locationValidationService.isValidLocation("Campus")).thenReturn(false);

        mvc.perform(post("/events/10/edit")
                        .session(sessionWithUser(1L))
                        .param("name","X")
                        .param("date","2025-10-05T12:00:00")
                        .param("location","Campus")
                        .param("capacity","100")
                        .param("price","0")
                        .param("tags","Music"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events/10"))
                .andExpect(flash().attribute("message", "Please enter a valid place or address."));
    }

    @Test
    @DisplayName("POST /events/{id}/edit -> missing tags -> flashes error")
    void editEvent_missingTags() throws Exception {
        when(locationValidationService.isValidLocation("Campus")).thenReturn(true);

        mvc.perform(post("/events/10/edit")
                        .session(sessionWithUser(1L))
                        .param("name","X")
                        .param("date","2025-10-05T12:00:00")
                        .param("location","Campus")
                        .param("capacity","100")
                        .param("price","0"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events/10"))
                .andExpect(flash().attribute("message", "Please select at least one tag."));
    }

    @Test
    @DisplayName("POST /events/{id}/edit -> unauthorized organiser -> flashes not authorized")
    void editEvent_notAuthorized() throws Exception {
        when(locationValidationService.isValidLocation("Campus")).thenReturn(true);
        when(service.updateEventDetails(eq(1L), eq(10), anyString(), any(), any(), anyString(), anyInt(), any())).thenReturn(false);

        mvc.perform(post("/events/10/edit")
                        .session(sessionWithUser(1L))
                        .param("name","X")
                        .param("date","2025-10-05T12:00:00")
                        .param("location","Campus")
                        .param("capacity","100")
                        .param("price","0")
                        .param("tags","Music"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events/10"))
                .andExpect(flash().attribute("message", "You are not authorized to edit this event."));
    }

    /* ------------------------------- delete event ------------------------------- */

    @Test
    @DisplayName("POST /events/{id}/delete -> happy path: deletes and redirects to /events")
    void deleteEvent_ok() throws Exception {
        when(service.deleteEvent(1L, 10)).thenReturn(true);

        mvc.perform(post("/events/10/delete").session(sessionWithUser(1L)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events"))
                .andExpect(flash().attribute("message", "Event deleted."));

        verify(service).deleteEvent(1L, 10);
    }

    @Test
    @DisplayName("POST /events/{id}/delete -> not authorised: redirects back to detail")
    void deleteEvent_notAuthorized() throws Exception {
        when(service.deleteEvent(1L, 10)).thenReturn(false);

        mvc.perform(post("/events/10/delete").session(sessionWithUser(1L)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events/10"))
                .andExpect(flash().attribute("message", "You are not authorized to delete this event."));
    }

    /* ------------------------------- tickets ------------------------------- */

    @Test
    @DisplayName("GET /tickets -> shows lists for logged-in user")
    void tickets_loggedIn() throws Exception {
        when(service.getUpcomingEventsForUser(1L)).thenReturn(List.of(event(1,"A")));
        when(service.getPastEventsForUser(1L)).thenReturn(List.of(event(2,"B")));

        mvc.perform(get("/tickets").session(sessionWithUser(1L)))
                .andExpect(status().isOk())
                .andExpect(view().name("event/tickets"))
                .andExpect(model().attributeExists("upcomingEvents", "pastEvents"));

        verify(service).getUpcomingEventsForUser(1L);
        verify(service).getPastEventsForUser(1L);
    }

    @Test
    @DisplayName("GET /tickets -> guest sees empty lists")
    void tickets_guest() throws Exception {
        mvc.perform(get("/tickets"))
                .andExpect(status().isOk())
                .andExpect(view().name("event/tickets"))
                .andExpect(model().attributeExists("upcomingEvents", "pastEvents"));
        verifyNoInteractions(service);
    }

    /* ------------------------------- image streaming ------------------------------- */

    @Test
    @DisplayName("GET /events/{id}/image -> 404 when no image")
    void image_notFound() throws Exception {
        when(service.fetchEventImage(10)).thenReturn(null);

        mvc.perform(get("/events/10/image"))
                .andExpect(status().isNotFound());
    }

//    @Test
//    @DisplayName("GET /events/{id}/image -> streams image with headers")
//    void image_ok() throws Exception {
//        byte[] data = "img".getBytes();
//        when(service.fetchEventImage(10)).thenReturn(new EventService.EventImage(data, "image/png", "x.png"));
//
//        mvc.perform(get("/events/10/image"))
//                .andExpect(status().isOk())
//                .andExpect(header().string("Content-Type", "image/png"))
//                .andExpect(header().string("Cache-Control", "public, max-age=3600"))
//                .andExpect(content().bytes(data));
//    }

    /* ------------------------------- attendees CSV ------------------------------- */

    @Test
    @DisplayName("GET /events/{id}/attendees.csv -> 403 when not organiser / denied")
    void attendees_forbidden() throws Exception {
        when(service.exportAttendeesCsv(1L, 10)).thenReturn(null);

        mvc.perform(get("/events/10/attendees.csv").session(sessionWithUser(1L)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /events/{id}/attendees.csv -> downloads CSV")
    void attendees_ok() throws Exception {
        byte[] csv = "name,email,qty\nAlice,alice@x,1\n".getBytes();
        when(service.exportAttendeesCsv(1L, 10)).thenReturn(csv);

        mvc.perform(get("/events/10/attendees.csv").session(sessionWithUser(1L)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv; charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"event-10-attendees.csv\""))
                .andExpect(content().bytes(csv));
    }
}
