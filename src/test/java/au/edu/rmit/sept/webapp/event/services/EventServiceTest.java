package au.edu.rmit.sept.webapp.event.services;

import au.edu.rmit.sept.webapp.event.models.EventModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@ActiveProfiles("test") // ensures test DB + data.sql are used
class EventServiceTest {

    @Autowired
    private EventService service;

    @Test
    void shouldReturnSearchResultsSortedByDateAscending() {
        List<EventModel> events = service.searchEvents(null, null, null, null);

        assertThat(events)
            .isNotEmpty()
            .isSortedAccordingTo((a, b) -> a.getDate().compareTo(b.getDate()));
    }
    
    @Test
    void shouldReturnAllEventsFromDatabase() {
        List<EventModel> events = service.getAllEvents();
        assertThat(events).isNotEmpty();
    }

    @Test
    void shouldFilterEventsByKeyword() {
        List<EventModel> events = service.searchEvents("music", null, null, null);
        assertThat(events).allMatch(e -> e.getName().toLowerCase().contains("music")
                                      || e.getDescription().toLowerCase().contains("music"));
    }
}
