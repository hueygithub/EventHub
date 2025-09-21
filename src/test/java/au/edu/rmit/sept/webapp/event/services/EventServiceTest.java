package au.edu.rmit.sept.webapp.event.services;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.event.models.EventDetailVM;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import au.edu.rmit.sept.webapp.event.support.EventNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class EventServiceTest {

    @Mock
    private EventRepository repository;

    @InjectMocks
    private EventService service;

    EventServiceTest() {
        MockitoAnnotations.openMocks(this);
    }

    // --- getAvailableCapacity ----------------------------------------------------
    @Test
    void getAvailableCapacity_returnsCapacityFromRepo() {
        when(repository.getAvailableCapacity(10)).thenReturn(42);

        int result = service.getAvailableCapacity(10);

        assertThat(result).isEqualTo(42);
    }

    // --- decrementCapacity ----------------------------------------------------
    @Test
    void decrementCapacity_delegatesToRepo() {
        service.decrementCapacity(5, 3);

        verify(repository).decrementCapacity(5, 3);
    }

    // --- getAllEvents ----------------------------------------------------
    @Test
    void getAllEvents_returnsListFromRepo() {
        when(repository.findAllVisible()).thenReturn(List.of(new EventModel()));

        List<EventModel> events = service.getAllEvents();

        assertThat(events).hasSize(1);
    }

    // --- searchEvents (with filters) ----------------------------------------------------
    @Test
    void searchEvents_withFilters_callsRepositorySearch() {
        when(repository.search("music", null, null, null))
                .thenReturn(List.of(new EventModel()));

        List<EventModel> events = service.searchEvents("music", null, null, null);

        assertThat(events).hasSize(1);
        verify(repository).search("music", null, null, null);
    }

    @Test
    void searchEvents_noFilters_returnsAllVisible() {
        when(repository.findAllVisible()).thenReturn(List.of(new EventModel()));

        List<EventModel> events = service.searchEvents(null, null, null, null);

        assertThat(events).hasSize(1);
        verify(repository).findAllVisible();
    }

    // --- getHighlightedEvents ----------------------------------------------------
    @Test
    void getHighlightedEvents_withUserId_returnsMatches() {
        when(repository.findHighlightedByUser(123, 5)).thenReturn(List.of(new EventModel()));

        List<EventModel> events = service.getHighlightedEvents(123, 5);

        assertThat(events).hasSize(1);
    }

    @Test
    void getHighlightedEvents_userIdNoMatches_fallsBackToUpcoming() {
        when(repository.findHighlightedByUser(123, 5)).thenReturn(List.of());
        when(repository.findUpcoming(5)).thenReturn(List.of(new EventModel()));

        List<EventModel> events = service.getHighlightedEvents(123, 5);

        assertThat(events).hasSize(1);
        verify(repository).findUpcoming(5);
    }

    @Test
    void getHighlightedEvents_noUserId_returnsUpcoming() {
        when(repository.findUpcoming(5)).thenReturn(List.of(new EventModel()));

        List<EventModel> events = service.getHighlightedEvents(null, 5);

        assertThat(events).hasSize(1);
    }

    // --- searchEvents(q, limit) ----------------------------------------------------
    @Test
    void searchEvents_withLimit_returnsSearchResults() {
        when(repository.searchTopN("party", 6)).thenReturn(List.of(new EventModel()));

        List<EventModel> events = service.searchEvents("party", 6);

        assertThat(events).hasSize(1);
    }

    @Test
    void searchEvents_blankQuery_returnsEmptyList() {
        List<EventModel> events = service.searchEvents("   ", 6);

        assertThat(events).isEmpty();
        verifyNoInteractions(repository);
    }

    // --- getEventDetail ----------------------------------------------------
    @Test
    void getEventDetail_returnsDetailViewModel() {
        EventModel e = new EventModel();
        e.setEventId(99);
        e.setLocation("RMIT");

        ClubModel club = new ClubModel();
        club.setClubId(7);

        when(repository.findById(99)).thenReturn(Optional.of(e));
        when(repository.findTagsByEventId(99)).thenReturn(List.of("tag1"));
        when(repository.findPrimaryClubByEventId(99)).thenReturn(club);
        when(repository.countMembersForClub(7)).thenReturn(42);
        when(repository.findMoreEvents(99, 3)).thenReturn(List.of(new EventModel()));

        EventDetailVM vm = service.getEventDetail(99);

        assertThat(vm.getEvent()).isSameAs(e);
        assertThat(vm.getClub()).isSameAs(club);
        assertThat(vm.getClubMembers()).isEqualTo(42);
        assertThat(vm.getTags()).containsExactly("tag1");
        assertThat(vm.getMoreEvents()).hasSize(1);
        assertThat(vm.getMapEmbedUrl()).contains("google.com/maps");
    }

    @Test
    void getEventDetail_eventNotFound_throwsException() {
        when(repository.findById(404)).thenReturn(Optional.empty());

        assertThrows(EventNotFoundException.class,
                () -> service.getEventDetail(404));
    }

    @Test
    void getEventDetail_blankLocation_resultsInNullMapEmbed() {
        EventModel e = new EventModel();
        e.setEventId(77);
        e.setLocation("   "); // blank

        when(repository.findById(77)).thenReturn(Optional.of(e));
        when(repository.findTagsByEventId(77)).thenReturn(List.of());
        when(repository.findPrimaryClubByEventId(77)).thenReturn(null);
        when(repository.findMoreEvents(77, 3)).thenReturn(List.of());

        EventDetailVM vm = service.getEventDetail(77);

        assertThat(vm.getMapEmbedUrl()).isNull();
    }

    // --- getTrendingEvents ----------------------------------------------------
    @Test
    void getTrendingEvents_returnsTrendingOrFallback() {
        when(repository.findTrending(5)).thenReturn(List.of());
        when(repository.findUpcoming(5)).thenReturn(List.of(new EventModel()));

        List<EventModel> events = service.getTrendingEvents(5);

        assertThat(events).hasSize(1);
    }

    // --- getTrendingEvents() overload ----------------------------------------------------
    @Test
    void getTrendingEvents_defaultLimit_callsNine() {
        when(repository.findTrending(9)).thenReturn(List.of(new EventModel()));

        List<EventModel> events = service.getTrendingEvents();

        assertThat(events).hasSize(1);
        verify(repository).findTrending(9);
    }
}
