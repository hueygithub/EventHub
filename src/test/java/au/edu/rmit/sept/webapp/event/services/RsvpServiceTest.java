package au.edu.rmit.sept.webapp.event.services;

import au.edu.rmit.sept.webapp.event.repositories.RsvpRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RsvpServiceTest {

    @Mock
    private RsvpRepository repo;

    @Mock
    private EventService eventService;

    @InjectMocks
    private RsvpService service;

    @Test
    @DisplayName("getRsvpIdForUserAndEvent delegates to repo and returns id/null")
    void getRsvpIdForUserAndEvent_basic() {
        when(repo.findRsvpIdByUserAndEvent(7L, 11)).thenReturn(123);
        Integer id = service.getRsvpIdForUserAndEvent(7L, 11);
        assertThat(id).isEqualTo(123);
        verify(repo).findRsvpIdByUserAndEvent(7L, 11);

        // null path
        when(repo.findRsvpIdByUserAndEvent(7L, 12)).thenReturn(null);
        assertThat(service.getRsvpIdForUserAndEvent(7L, 12)).isNull();
        verify(repo).findRsvpIdByUserAndEvent(7L, 12);
    }

    @Test
    @DisplayName("ensureRsvp increments quantity by 1 and does not touch EventService")
    void ensureRsvp_incrementsOne_onlyRepo() {
        service.ensureRsvp(5L, 99);
        verify(repo).addOrIncrementTickets(5L, 99, 1);
        verifyNoInteractions(eventService);
    }

    @Test
    @DisplayName("purchaseTickets adds/increments RSVP then decrements event capacity (same quantity)")
    void purchaseTickets_addsThenDecrements() {
        long userId = 42L;
        int eventId = 8;
        int quantity = 3;

        service.purchaseTickets(userId, eventId, quantity);

        // Ensure call order (first repo, then event capacity)
        InOrder inOrder = inOrder(repo, eventService);
        inOrder.verify(repo).addOrIncrementTickets(userId, eventId, quantity);
        inOrder.verify(eventService).decrementCapacity(eventId, quantity);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    @DisplayName("cancelRsvp returns the repo delete result")
    void cancelRsvp_returnsBoolean() {
        when(repo.delete(10L, 4)).thenReturn(true);
        when(repo.delete(11L, 5)).thenReturn(false);

        assertThat(service.cancelRsvp(10L, 4)).isTrue();
        assertThat(service.cancelRsvp(11L, 5)).isFalse();

        verify(repo).delete(10L, 4);
        verify(repo).delete(11L, 5);
    }

    @Test
    @DisplayName("isRsvp delegates to repo.exists")
    void isRsvp_delegates() {
        when(repo.exists(1L, 2)).thenReturn(true);
        when(repo.exists(1L, 3)).thenReturn(false);

        assertThat(service.isRsvp(1L, 2)).isTrue();
        assertThat(service.isRsvp(1L, 3)).isFalse();

        verify(repo).exists(1L, 2);
        verify(repo).exists(1L, 3);
    }

    @Test
    @DisplayName("countRsvps delegates to repo.countForEvent")
    void countRsvps_delegates() {
        when(repo.countForEvent(77)).thenReturn(5);
        assertThat(service.countRsvps(77)).isEqualTo(5);
        verify(repo).countForEvent(77);
    }

    @Test
    @DisplayName("findEventIdsByUser delegates to repo.findEventIdsByUser")
    void findEventIdsByUser_delegates() {
        when(repo.findEventIdsByUser(6L)).thenReturn(List.of(2, 4, 6));
        assertThat(service.findEventIdsByUser(6L)).containsExactly(2, 4, 6);
        verify(repo).findEventIdsByUser(6L);
    }
}
