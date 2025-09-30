package au.edu.rmit.sept.webapp.event.controllers;

import au.edu.rmit.sept.webapp.event.models.EventDetailVM;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.services.EventService;
import au.edu.rmit.sept.webapp.event.services.RsvpService;
import au.edu.rmit.sept.webapp.user.repositories.UserRepository;
import au.edu.rmit.sept.webapp.common.services.TagService;
import au.edu.rmit.sept.webapp.common.services.LocationValidationService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EventController.class)
@ActiveProfiles("test")
class EventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EventService eventService;

    @MockBean
    private RsvpService rsvpService;

    // Needed for GlobalControllerAdvice
    @MockBean
    private UserRepository userRepository;

    // Needed for NavbarModelAdvice (we don't need to stub any methods)
    @MockBean
    private TagService tagService;

        // Needed due to new constructor dependency in EventController
        @MockBean
        private LocationValidationService locationValidationService;

    @Test
    @DisplayName("Landing page renders trending events")
    void landingPageRendersTrending() throws Exception {
        when(eventService.getTrendingEvents(9))
                .thenReturn(List.of(new EventModel()));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("landing/landing"))
                .andExpect(model().attributeExists("trending"));
    }

    @Test
    @DisplayName("List events populates search model attributes")
    void listEventsPopulatesModel() throws Exception {
        when(eventService.searchEvents(Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any()))
                .thenReturn(List.of(new EventModel()));
        when(eventService.getHighlightedEvents(Mockito.any(), eq(5)))
                .thenReturn(List.of(new EventModel()));

        mockMvc.perform(get("/events")
                        .param("q", "hackathon")
                        .param("category", "Tech"))
                .andExpect(status().isOk())
                .andExpect(view().name("event/event"))
                .andExpect(model().attributeExists("events"))
                .andExpect(model().attributeExists("highlighted"))
                .andExpect(model().attribute("searchContext", "events"));
    }

    @Test
    @DisplayName("Event detail page renders with share attributes")
    void eventDetailRenders() throws Exception {
        EventModel model = new EventModel();
        model.setEventId(1);
        model.setName("Test Event");
        model.setDate(LocalDateTime.now().plusDays(1));
        model.setLocation("Campus");

        EventDetailVM vm = new EventDetailVM();
        vm.setEvent(model);

        when(eventService.getEventDetail(1)).thenReturn(vm);
        when(rsvpService.isRsvp(Mockito.anyLong(), eq(1))).thenReturn(true);

        mockMvc.perform(get("/events/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("event/detail"))
                .andExpect(model().attributeExists("vm"))
                .andExpect(model().attributeExists("shareText"))
                .andExpect(model().attributeExists("shareUrl"));
    }

    @Test
    @DisplayName("Suggest API returns JSON list of suggestions")
    void suggestApiReturnsJson() throws Exception {
        EventModel event = new EventModel();
        event.setEventId(10);
        event.setName("Hackathon");

        when(eventService.searchEvents("hackathon", 6))
                .thenReturn(List.of(event));

        mockMvc.perform(get("/api/events/suggest").param("q", "hackathon"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$[0].name").value("Hackathon"));
    }

    @Test
    @DisplayName("Unrsvp event redirects to profile")
    void unrsvpRedirects() throws Exception {
        mockMvc.perform(post("/events/1/unrsvp")
                        .sessionAttr("userId", 5L))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile?tab=overview"));

        Mockito.verify(rsvpService).cancelRsvp(5L, 1);
    }

    @Test
    @DisplayName("Tickets page returns dummy data")
    void ticketsPageReturnsView() throws Exception {
        mockMvc.perform(get("/tickets"))
                .andExpect(status().isOk())
                .andExpect(view().name("event/tickets"))
                .andExpect(model().attributeExists("upcomingEvents"))
                .andExpect(model().attributeExists("pastEvents"));
    }
}
