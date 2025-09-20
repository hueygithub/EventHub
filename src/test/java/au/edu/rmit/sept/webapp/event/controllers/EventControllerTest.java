package au.edu.rmit.sept.webapp.event.controllers;

import au.edu.rmit.sept.webapp.Application;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = Application.class, properties = "spring.profiles.active=test")
@AutoConfigureMockMvc
class EventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EventRepository repository;

    private static final int TEST_USER_ID = 999_001;

    @BeforeEach
    void setUp() {
        ensureTestUser(TEST_USER_ID);
    }

    @Test
    void shouldRenderEventsSortedByDateAscending() throws Exception {
        var mvcResult = mockMvc.perform(get("/events"))
                .andExpect(status().isOk())
                .andExpect(view().name("event/event"))
                .andExpect(model().attributeExists("events"))
                .andReturn();

        @SuppressWarnings("unchecked")
        var events = (List<EventModel>) mvcResult.getModelAndView().getModel().get("events");

        assertThat(events)
                .isNotEmpty()
                .isSortedAccordingTo((a, b) -> a.getDate().compareTo(b.getDate()));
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
                .andReturn();

        @SuppressWarnings("unchecked")
        List<EventModel> events = (List<EventModel>) mvcResult.getModelAndView().getModel().get("events");
        assertThat(events).isNotEmpty();

        for (EventModel event : events) {
            var tags = repository.findTagsByEventId(event.getEventId());
            assertThat(tags).anyMatch(tag -> tag.equalsIgnoreCase("Culture"));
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
        mockMvc.perform(get("/api/events/suggest").param("q", "party"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"));
    }

    @Test
    void shouldSearchEventsByKeyword() throws Exception {
        int organiserId = ensureTestUser();

        var e = new EventModel();
        e.setOrganiser(organiserId);
        e.setName("Welcome Party");
        e.setDescription("Semester kick-off party");
        e.setDate(LocalDateTime.now().plusDays(1));
        repository.save(e);

        var mvcResult = mockMvc.perform(get("/events").param("q", "party"))
                .andExpect(status().isOk())
                .andExpect(view().name("event/event"))
                .andExpect(model().attributeExists("events"))
                .andReturn();

        @SuppressWarnings("unchecked")
        List<EventModel> events = (List<EventModel>) mvcResult.getModelAndView().getModel().get("events");

        assertThat(events).isNotEmpty()
                .anySatisfy(ev ->
                        assertThat((ev.getName() + " " + String.valueOf(ev.getDescription())).toLowerCase())
                                .contains("party")
                );
    }

    @Test
    void shouldFilterFreeEvents() throws Exception {
        var mvcResult = mockMvc.perform(get("/events").param("price", "free"))
                .andExpect(status().isOk())
                .andReturn();

        @SuppressWarnings("unchecked")
        List<EventModel> events = (List<EventModel>) mvcResult.getModelAndView().getModel().get("events");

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
        List<EventModel> events = (List<EventModel>) mvcResult.getModelAndView().getModel().get("events");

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
                (e.getName().toLowerCase().contains("music") ||
                        (e.getDescription() != null && e.getDescription().toLowerCase().contains("music"))) &&
                        (e.getPrice() == null || e.getPrice().doubleValue() == 0.0) &&
                        e.getDate().isAfter(LocalDateTime.now().minusSeconds(1)) &&
                        e.getDate().isBefore(LocalDateTime.now().plusWeeks(1))
        );
    }

    // --- helpers ---------------------------------------------------------

    private void ensureTestUser(int userId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM `User` WHERE `UserID` = ?",
                Integer.class,
                userId
        );
        if (count == null || count == 0) {
            jdbc.update(
                    "INSERT INTO `User` (`UserID`,`Name`,`DOB`,`Email`,`Password`,`ImageURL`) " +
                            "VALUES (?,?,?,?,?,?)",
                    userId,
                    "Test User",
                    null,
                    "testuser@example.com",
                    "$2a$10$testHash",
                    null
            );
        }
    }

    /** Overload: creates default test user and returns id for use as organiser */
    private int ensureTestUser() {
        ensureTestUser(TEST_USER_ID);
        return TEST_USER_ID;
    }
}
