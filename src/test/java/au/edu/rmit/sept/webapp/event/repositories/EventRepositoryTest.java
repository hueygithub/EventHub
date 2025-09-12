package au.edu.rmit.sept.webapp.event.repositories;

import au.edu.rmit.sept.webapp.event.models.EventModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.profiles.active=test")
@Transactional
@Import(EventRepository.class) // since it’s not an interface
class EventRepositoryTest {

    @Autowired
    private EventRepository repository;

    @Test
    void shouldReturnEventsSortedByDateAscending() {
        List<EventModel> events = repository.findAllVisible();

        assertThat(events)
            .isNotEmpty()
            .isSortedAccordingTo((a, b) -> a.getDate().compareTo(b.getDate()));
    }
    
    @Test
    void shouldReturnSearchResultsSortedByDateAscending() {
        List<EventModel> events = repository.search(null, null, null, null);

        assertThat(events)
            .isNotEmpty()
            .isSortedAccordingTo((a, b) -> a.getDate().compareTo(b.getDate()));
    }

    @Test
    void shouldFindAllVisibleEvents() {
        List<EventModel> events = repository.findAllVisible();
        assertThat(events).isNotEmpty();
    }

    @Test
    void shouldSearchEventsByCategory() {
        var events = repository.search(null, "culture", null, null);

        assertThat(events).isNotEmpty();

        for (var e : events) {
            var tags = repository.findTagsByEventId(e.getEventId());

            boolean hasCulture = tags.stream()
                                    .anyMatch(t -> t.equalsIgnoreCase("Culture"));

            assertThat(hasCulture)
                .as("Event %s should have 'Culture' tag", e.getName())
                .isTrue();
        }
    }

}
