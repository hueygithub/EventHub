package au.edu.rmit.sept.webapp.event.services;

import au.edu.rmit.sept.webapp.event.repositories.RsvpRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

    // --- cancelRsvp --------------------------------------------------
    @Test
    void cancelRsvp_existingRsvp_returnsTrue() {
        when(repo.delete(123L, 10)).thenReturn(true);

        boolean result = service.cancelRsvp(123L, 10);

        assertThat(result).isTrue();
        verify(repo).delete(123L, 10);
        verifyNoMoreInteractions(repo, eventService);
    }

    @Test
    void cancelRsvp_noRsvp_returnsFalse() {
        when(repo.delete(123L, 10)).thenReturn(false);

        boolean result = service.cancelRsvp(123L, 10);

        assertThat(result).isFalse();
        verify(repo).delete(123L, 10);
        verifyNoMoreInteractions(repo, eventService);
    }

    // --- isRsvp --------------------------------------------------
    @Test
    void isRsvp_existingRsvp_returnsTrue() {
        when(repo.exists(123L, 10)).thenReturn(true);

        boolean result = service.isRsvp(123L, 10);

        assertThat(result).isTrue();
        verify(repo).exists(123L, 10);
        verifyNoMoreInteractions(repo, eventService);
    }

    @Test
    void isRsvp_noRsvp_returnsFalse() {
        when(repo.exists(123L, 10)).thenReturn(false);

        boolean result = service.isRsvp(123L, 10);

        assertThat(result).isFalse();
        verify(repo).exists(123L, 10);
        verifyNoMoreInteractions(repo, eventService);
    }

    // --- countRsvps --------------------------------------------------
    @Test
    void countRsvps_returnsRepoCount() {
        when(repo.countForEvent(10)).thenReturn(5);

        int count = service.countRsvps(10);

        assertThat(count).isEqualTo(5);
        verify(repo).countForEvent(10);
        verifyNoMoreInteractions(repo, eventService);
    }

    // --- findEventIdsByUser -----------------------------------------
    @Test
    void findEventIdsByUser_returnsListFromRepo() {
        when(repo.findEventIdsByUser(123L)).thenReturn(List.of(1, 2, 3));

        List<Integer> result = service.findEventIdsByUser(123L);

        assertThat(result).containsExactly(1, 2, 3);
        verify(repo).findEventIdsByUser(123L);
        verifyNoMoreInteractions(repo, eventService);
    }

    @Test
    void findEventIdsByUser_noEvents_returnsEmptyList() {
        when(repo.findEventIdsByUser(999L)).thenReturn(List.of());

        List<Integer> result = service.findEventIdsByUser(999L);

        assertThat(result).isEmpty();
        verify(repo).findEventIdsByUser(999L);
        verifyNoMoreInteractions(repo, eventService);
    }

    // --- getRsvpIdForUserAndEvent -----------------------------------
    @Test
    void getRsvpIdForUserAndEvent_returnsRsvpId_whenPresent() {
        when(repo.findRsvpIdByUserAndEvent(2L, 1)).thenReturn(1);

        Integer id = service.getRsvpIdForUserAndEvent(2L, 1);

        assertThat(id).isEqualTo(1);
        verify(repo).findRsvpIdByUserAndEvent(2L, 1);
        verifyNoMoreInteractions(repo, eventService);
    }

    @Test
    void getRsvpIdForUserAndEvent_returnsNull_whenAbsent() {
        when(repo.findRsvpIdByUserAndEvent(2L, 999)).thenReturn(null);

        Integer id = service.getRsvpIdForUserAndEvent(2L, 999);

        assertThat(id).isNull();
        verify(repo).findRsvpIdByUserAndEvent(2L, 999);
        verifyNoMoreInteractions(repo, eventService);
    }

    // --- ensureRsvp --------------------------------------------------
    @Test
    void ensureRsvp_insertsOrIncrementsQuantityByOne() {
        service.ensureRsvp(1L, 1);

        verify(repo).addOrIncrementTickets(1L, 1, 1);
        verifyNoMoreInteractions(repo, eventService);
    }

    // --- purchaseTickets --------------------------------------------
    // Assumption: service.purchaseTickets(userId, eventId, qty) will:
    // 1) Check available capacity via eventService.getAvailableCapacity(eventId)
    // 2) Decrement capacity via eventService.decrementCapacity(eventId, qty)
    // 3) Add/increment RSVP via repo.addOrIncrementTickets(userId, eventId, qty)
    @Test
    void purchaseTickets_happyPath_callsRepoAndDecrementsCapacity() {
        when(eventService.getAvailableCapacity(2)).thenReturn(5);

        service.purchaseTickets(2L, 2, 3);

        verify(eventService).getAvailableCapacity(2);
        verify(eventService).decrementCapacity(2, 3);
        verify(repo).addOrIncrementTickets(2L, 2, 3);
        verifyNoMoreInteractions(repo, eventService);
    }

    @Test
    void purchaseTickets_zeroOrNegativeQuantity_doesNothing() {
        service.purchaseTickets(2L, 2, 0);
        service.purchaseTickets(2L, 2, -1);

        verify(repo, never()).addOrIncrementTickets(anyLong(), anyInt(), anyInt());
        verify(eventService, never()).decrementCapacity(anyInt(), anyInt());
        verifyNoMoreInteractions(repo, eventService);
    }

    @Test
    void purchaseTickets_insufficientCapacity_doesNotBookOrDecrement() {
        // If your implementation throws on oversell, assertThrows here instead.
        service.purchaseTickets(9L, 5, 51);

        verify(eventService).getAvailableCapacity(5);
        verify(repo, never()).addOrIncrementTickets(anyLong(), anyInt(), anyInt());
        verify(eventService, never()).decrementCapacity(anyInt(), anyInt());
        verifyNoMoreInteractions(repo, eventService);
    }
}
