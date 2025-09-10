package au.edu.rmit.sept.webapp.event.services;

import au.edu.rmit.sept.webapp.event.models.EventDetailVM;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.models.EventStatusModel;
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

    @Test
    void shouldReturnAllVisibleEvents() {
        List<EventModel> events = service.getAllEvents();
        assertThat(events).isNotEmpty();
        assertThat(events)
            .allSatisfy(e -> assertThat(e.getStatus()).isNotEqualTo(EventStatusModel.DELETED));

    }

    @Test
    void searchWithNoFiltersShouldReturnAllVisible() {
        List<EventModel> events = service.searchEvents(null, null, null, null);
        assertThat(events).isNotEmpty();
    }

    @Test
    void shouldReturnHighlightedEventsForUser() {
        List<EventModel> events = service.getHighlightedEvents(1, 5);
        assertThat(events).isNotEmpty();
    }

    @Test
    void shouldReturnEventDetail() {
        EventDetailVM vm = service.getEventDetail(1); // assumes seeded event exists
        assertThat(vm.getEvent()).isNotNull();
        assertThat(vm.getTags()).isNotNull();
        assertThat(vm.getMoreEvents()).isNotEmpty();
    }

}
