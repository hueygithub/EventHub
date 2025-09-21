package au.edu.rmit.sept.webapp.event.services;

import au.edu.rmit.sept.webapp.event.repositories.RsvpRepository;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class RsvpServiceTest {

    @Mock
    private RsvpRepository repo;

    @InjectMocks
    private RsvpService service;

    RsvpServiceTest() {
        MockitoAnnotations.openMocks(this);
    }

    // --- ensureRsvp --------------------------------------------------
    @Test
    void ensureRsvp_delegatesToInsertIfAbsent() {
        service.ensureRsvp(123L, 10);

        verify(repo).insertIfAbsent(123L, 10);
    }

    // --- cancelRsvp --------------------------------------------------
    @Test
    void cancelRsvp_existingRsvp_returnsTrue() {
        when(repo.delete(123L, 10)).thenReturn(true);

        boolean result = service.cancelRsvp(123L, 10);

        assertThat(result).isTrue();
    }

    @Test
    void cancelRsvp_noRsvp_returnsFalse() {
        when(repo.delete(123L, 10)).thenReturn(false);

        boolean result = service.cancelRsvp(123L, 10);

        assertThat(result).isFalse();
    }

    // --- isRsvp --------------------------------------------------
    @Test
    void isRsvp_existingRsvp_returnsTrue() {
        when(repo.exists(123L, 10)).thenReturn(true);

        boolean result = service.isRsvp(123L, 10);

        assertThat(result).isTrue();
    }

    @Test
    void isRsvp_noRsvp_returnsFalse() {
        when(repo.exists(123L, 10)).thenReturn(false);

        boolean result = service.isRsvp(123L, 10);

        assertThat(result).isFalse();
    }

    // --- countRsvps --------------------------------------------------
    @Test
    void countRsvps_returnsRepoCount() {
        when(repo.countForEvent(10)).thenReturn(5);

        int count = service.countRsvps(10);

        assertThat(count).isEqualTo(5);
    }

    // --- findEventIdsByUser --------------------------------------------------
    @Test
    void findEventIdsByUser_returnsListFromRepo() {
        when(repo.findEventIdsByUser(123L)).thenReturn(List.of(1, 2, 3));

        List<Integer> result = service.findEventIdsByUser(123L);

        assertThat(result).containsExactly(1, 2, 3);
    }

    @Test
    void findEventIdsByUser_noEvents_returnsEmptyList() {
        when(repo.findEventIdsByUser(999L)).thenReturn(List.of());

        List<Integer> result = service.findEventIdsByUser(999L);

        assertThat(result).isEmpty();
    }
}
