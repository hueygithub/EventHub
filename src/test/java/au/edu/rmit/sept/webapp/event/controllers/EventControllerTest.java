package au.edu.rmit.sept.webapp.event.controllers;

import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import au.edu.rmit.sept.webapp.event.services.EventService;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;

@SpringBootTest(properties = "spring.profiles.active=test")
@AutoConfigureMockMvc
class EventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EventRepository repository;

    @Autowired
    private EventService service;

    @Test
    void shouldRenderEventsSortedByDateAscending() throws Exception {
        var mvcResult = mockMvc.perform(get("/events"))
            .andExpect(status().isOk())
            .andExpect(view().name("event/event"))
            .andReturn();

        @SuppressWarnings("unchecked")
        List<EventModel> events = (List<EventModel>) mvcResult.getModelAndView().getModel().get("events");

        assertThat(events).isSortedAccordingTo((a, b) -> a.getDate().compareTo(b.getDate()));
    }

    @Test
    void homepageLoadsAndShowsEvents() throws Exception {
        mockMvc.perform(get("/events"))
                .andExpect(status().isOk())
                .andExpect(view().name("event/event"))
                .andExpect(model().attributeExists("events"))
                .andExpect(model().attributeExists("highlighted"));
    }

    @Test
    void shouldFilterByCategoryCulture() throws Exception {
        var mvcResult = mockMvc.perform(get("/events").param("category", "culture"))
                .andExpect(status().isOk())
                .andExpect(view().name("event/event"))
                .andExpect(model().attributeExists("events"))
                .andReturn();

        @SuppressWarnings("unchecked")
        List<EventModel> events = (List<EventModel>) mvcResult.getModelAndView().getModel()
                .get("events");

        assertThat(events).isNotEmpty();

        for (EventModel event : events) {
            var tags = repository.findTagsByEventId(event.getEventId());
            assertThat(tags)
                    .anyMatch(tag -> tag.equalsIgnoreCase("Culture"));
        }
    }

    @Test
    void shouldReturnEventDetailPage() throws Exception {
        mockMvc.perform(get("/events/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("event/detail"))
                .andExpect(model().attributeExists("vm"))
                .andExpect(model().attributeExists("shareText"));
    }

    @Test
    void shouldReturnSuggestionsAsJson() throws Exception {
        mockMvc.perform(get("/api/events/suggest")
                        .param("q", "party"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"));
    }

    @Test
    void shouldSearchEventsByKeyword() throws Exception {
        var mvcResult = mockMvc.perform(get("/events").param("q", "party"))
                .andExpect(status().isOk())
                .andExpect(view().name("event/event"))
                .andExpect(model().attributeExists("events"))
                .andReturn();

        @SuppressWarnings("unchecked")
        List<EventModel> events = (List<EventModel>) mvcResult.getModelAndView()
                .getModel().get("events");

        assertThat(events).anySatisfy(event ->
            assertThat(event.getName().toLowerCase()).contains("party")
        );
    }

    @Test
    void shouldFilterFreeEvents() throws Exception {
        var mvcResult = mockMvc.perform(get("/events").param("price", "free"))
                .andExpect(status().isOk())
                .andExpect(view().name("event/event"))
                .andReturn();

        @SuppressWarnings("unchecked")
        List<EventModel> events = (List<EventModel>) mvcResult.getModelAndView()
                .getModel().get("events");

        assertThat(events).allMatch(event ->
            event.getPrice() == null || event.getPrice().doubleValue() == 0.0
        );
    }

    @Test
    void shouldFilterEventsHappeningThisWeek() throws Exception {
        var mvcResult = mockMvc.perform(get("/events").param("dates", "week"))
                .andExpect(status().isOk())
                .andReturn();

        @SuppressWarnings("unchecked")
        List<EventModel> events = (List<EventModel>) mvcResult.getModelAndView()
                .getModel().get("events");

        assertThat(events).allMatch(e ->
            e.getDate().isAfter(LocalDateTime.now().minusSeconds(1)) &&
            e.getDate().isBefore(LocalDateTime.now().plusWeeks(1))
        );
    }

    @Test
    void shouldReturnEmptyListForUnknownCategory() throws Exception {
        var mvcResult = mockMvc.perform(get("/events").param("category", "nonexistent"))
                .andExpect(status().isOk())
                .andExpect(view().name("event/event"))
                .andReturn();

        @SuppressWarnings("unchecked")
        List<EventModel> events = (List<EventModel>) mvcResult.getModelAndView().getModel().get("events");
        assertThat(events).isEmpty();
    }

    @Test
    void shouldReturn404ForNonexistentEventDetail() throws Exception {
        mockMvc.perform(get("/events/999999"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void shouldReturnPaidEvents() throws Exception {
        var mvcResult = mockMvc.perform(get("/events").param("price", "paid"))
                .andExpect(status().isOk())
                .andReturn();

        @SuppressWarnings("unchecked")
        List<EventModel> events = (List<EventModel>) mvcResult.getModelAndView().getModel().get("events");
        assertThat(events).allMatch(event ->
            event.getPrice() != null && event.getPrice().doubleValue() > 0.0
        );
    }

    @Test
    void shouldReturnEventsForToday() throws Exception {
        var mvcResult = mockMvc.perform(get("/events").param("dates", "today"))
                .andExpect(status().isOk())
                .andReturn();

        @SuppressWarnings("unchecked")
        List<EventModel> events = (List<EventModel>) mvcResult.getModelAndView().getModel().get("events");
        assertThat(events).allMatch(e ->
            e.getDate().toLocalDate().equals(LocalDateTime.now().toLocalDate())
        );
    }

    @Test
    void shouldReturnEventsForThisMonth() throws Exception {
        var mvcResult = mockMvc.perform(get("/events").param("dates", "month"))
                .andExpect(status().isOk())
                .andReturn();

        @SuppressWarnings("unchecked")
        List<EventModel> events = (List<EventModel>) mvcResult.getModelAndView().getModel().get("events");
        var now = LocalDateTime.now();
        assertThat(events).allMatch(e ->
            e.getDate().getMonth() == now.getMonth() && e.getDate().getYear() == now.getYear()
        );
    }

    @Test
    void shouldReturnEventsWithMultipleFilters() throws Exception {
        var mvcResult = mockMvc.perform(get("/events")
                .param("q", "music")
                .param("category", "Music")
                .param("price", "free")
                .param("dates", "week"))
                .andExpect(status().isOk())
                .andReturn();

        @SuppressWarnings("unchecked")
        List<EventModel> events = (List<EventModel>) mvcResult.getModelAndView().getModel().get("events");
        assertThat(events).allMatch(e ->
            (e.getName().toLowerCase().contains("music") || (e.getDescription() != null && e.getDescription().toLowerCase().contains("music"))) &&
            (e.getPrice() == null || e.getPrice().doubleValue() == 0.0) &&
            e.getDate().isAfter(LocalDateTime.now().minusSeconds(1)) &&
            e.getDate().isBefore(LocalDateTime.now().plusWeeks(1))
        );
    }
}
