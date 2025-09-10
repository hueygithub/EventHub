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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;


import java.time.LocalDateTime;
import java.util.List;

@SpringBootTest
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
        EventModel later = new EventModel();
        later.setEventId(1);
        later.setName("Later Event");
        later.setDate(LocalDateTime.now().plusDays(5));

        EventModel sooner = new EventModel();
        sooner.setEventId(2);
        sooner.setName("Sooner Event");
        sooner.setDate(LocalDateTime.now().plusDays(1));

        given(service.searchEvents(any(), any(), any(), any()))
            .willReturn(List.of(sooner, later));

        mockMvc.perform(get("/events"))
            .andExpect(status().isOk())
            .andExpect(view().name("event/event"))
            .andExpect(model().attributeExists("events"))
            .andExpect(model().attribute("events", List.of(sooner, later))); // check order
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
    void shouldFilterByCategorySports() throws Exception {
        var mvcResult = mockMvc.perform(get("/events").param("category", "sports"))
                .andExpect(status().isOk())
                .andExpect(view().name("event/event"))
                .andExpect(model().attributeExists("events"))
                .andReturn();

        @SuppressWarnings("unchecked")
        List<EventModel> events = (List<EventModel>) mvcResult.getModelAndView().getModel()
                .get("events");

        assertThat(events).isNotEmpty();

        for (EventModel event : events) {
            // use the repository directly to check tags
            var tags = repository.findTagsByEventId(event.getEventId());
            assertThat(tags)
                    .anyMatch(tag -> tag.equalsIgnoreCase("Sports"));
        }
    }

    @Test
    void shouldReturnEventDetailPage() throws Exception {
        mockMvc.perform(get("/events/1")) // assumes event with ID=1 exists in seed.sql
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
}
