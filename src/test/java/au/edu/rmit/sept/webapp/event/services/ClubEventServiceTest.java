package au.edu.rmit.sept.webapp.event.services;

import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClubEventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @InjectMocks
    private ClubEventService service;

    @Test
    @DisplayName("getUpcomingEventsForClub delegates to repository and returns its result")
    void getUpcomingEventsForClub_delegates() {
        int clubId = 123;
        EventModel e1 = new EventModel();
        EventModel e2 = new EventModel();

        when(eventRepository.findUpcomingEventsForClub(clubId))
                .thenReturn(List.of(e1, e2));

        List<EventModel> result = service.getUpcomingEventsForClub(clubId);

        assertThat(result).containsExactly(e1, e2);
        verify(eventRepository).findUpcomingEventsForClub(clubId);
        verifyNoMoreInteractions(eventRepository);
    }

    @Test
    @DisplayName("getUpcomingEventsForClub returns empty list when repository returns empty")
    void getUpcomingEventsForClub_empty() {
        int clubId = 999;

        when(eventRepository.findUpcomingEventsForClub(clubId))
                .thenReturn(List.of());

        List<EventModel> result = service.getUpcomingEventsForClub(clubId);

        assertThat(result).isEmpty();
        verify(eventRepository).findUpcomingEventsForClub(clubId);
        verifyNoMoreInteractions(eventRepository);
    }
}
