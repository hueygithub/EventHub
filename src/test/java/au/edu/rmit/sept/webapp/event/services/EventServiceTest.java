package au.edu.rmit.sept.webapp.event.services;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.repositories.ClubRepository;
import au.edu.rmit.sept.webapp.event.models.EventDetailVM;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.models.EventStatusModel;
import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import au.edu.rmit.sept.webapp.user.repositories.NotificationRepository;
import io.github.cdimascio.dotenv.Dotenv;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Pure unit tests for EventService (no DB, no Spring context).
 */
@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock private EventRepository repository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private ClubRepository clubRepository;

    @InjectMocks private EventService service;

    /* ------------------------- Helpers ------------------------- */

    private static EventModel event(int id, String name, LocalDateTime date) {
        EventModel e = new EventModel();
        e.setEventId(id);
        e.setOrganiser(99);
        e.setName(name);
        e.setDescription("desc");
        e.setDate(date);
        e.setLocation("RMIT Storey Hall");
        e.setCapacity(50);
        e.setPrice(BigDecimal.TEN);
        e.setStatus(EventStatusModel.ACTIVE);
        return e;
    }

    private static ClubModel club(int id, String name) {
        ClubModel c = new ClubModel();
        c.setClubId(id);
        c.setName(name);
        c.setDescription("club-desc");
        return c;
    }

    /* ------------------------- search + trending ------------------------- */

    @Test
    @DisplayName("searchEvents -> no filters calls findAllVisible; with filters calls search")
    void searchEvents_routing() {
        var all = List.of(event(1, "A", LocalDateTime.now().plusDays(1)));
        when(repository.findAllVisible()).thenReturn(all);

        // no filters
        var r1 = service.searchEvents(null, null, null, null);
        assertThat(r1).isEqualTo(all);
        verify(repository).findAllVisible();
        verify(repository, never()).search(any(), any(), any(), any());

        reset(repository);
        when(repository.search(eq("hack"), isNull(), isNull(), isNull()))
                .thenReturn(List.of(event(2, "Hackathon", LocalDateTime.now().plusDays(2))));

        // with q only (trims)
        var r2 = service.searchEvents("  hack  ", null, null, null);
        assertThat(r2).hasSize(1);
        verify(repository).search(eq("hack"), isNull(), isNull(), isNull());
    }

    @Test
    @DisplayName("searchEvents(q, limit) -> blank q returns empty without hitting repo")
    void searchEvents_blank_returnsEmpty_withoutRepoCall() {
        var result = service.searchEvents("   ", 5);

        assertThat(result).isEmpty();
        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("getHighlightedEvents -> uses user matches else falls back to upcoming")
    void highlighted_fallback() {
        when(repository.findHighlightedByUser(7, 3)).thenReturn(List.of());
        when(repository.findUpcoming(3)).thenReturn(List.of(event(1, "Next", LocalDateTime.now().plusDays(1))));
        var r1 = service.getHighlightedEvents(7, 3);
        assertThat(r1).hasSize(1);
        verify(repository).findHighlightedByUser(7, 3);
        verify(repository).findUpcoming(3);

        reset(repository);
        when(repository.findHighlightedByUser(7, 3)).thenReturn(List.of(event(2,"Match", LocalDateTime.now().plusDays(2))));
        var r2 = service.getHighlightedEvents(7, 3);
        assertThat(r2).extracting(EventModel::getName).containsExactly("Match");
        verify(repository).findHighlightedByUser(7, 3);
        verify(repository, never()).findUpcoming(anyInt());
    }

    @Test
    @DisplayName("getTrendingEvents -> primary list else fallback to upcoming")
    void trending_fallback() {
        when(repository.findTrending(9)).thenReturn(List.of());
        when(repository.findUpcoming(9)).thenReturn(List.of(event(5,"Upcoming", LocalDateTime.now().plusDays(5))));
        var r = service.getTrendingEvents(); // default 9
        assertThat(r).hasSize(1);
        verify(repository).findTrending(9);
        verify(repository).findUpcoming(9);
    }

    /* ------------------------- detail ------------------------- */

    @Test
    @DisplayName("getEventDetail builds VM with tags, club, members, more, and map URL")
    void detail_buildsVm() {
        int id = 42;
        var ev = event(id, "Gala", LocalDateTime.now().plusDays(3));
        ev.setLocation("RMIT Storey Hall");
        when(repository.findById(id)).thenReturn(java.util.Optional.of(ev));
        when(repository.findTagsByEventId(id)).thenReturn(List.of("Tech","Culture"));
        when(repository.findPrimaryClubByEventId(id)).thenReturn(club(3,"RUSU"));
        when(repository.countMembersForClub(3)).thenReturn(123);
        when(repository.findMoreEvents(id, 3)).thenReturn(List.of(event(7,"Another", LocalDateTime.now().plusDays(10))));

        EventDetailVM vm = service.getEventDetail(id);

        assertThat(vm.getEvent().getName()).isEqualTo("Gala");
        assertThat(vm.getTags()).containsExactly("Tech","Culture");
        assertThat(vm.getClub().getName()).isEqualTo("RUSU");
        assertThat(vm.getClubMembers()).isEqualTo(123);
        assertThat(vm.getMoreEvents()).hasSize(1);
        assertThat(vm.getMapEmbedUrl()).contains("https://www.google.com/maps?q=");
        assertThat(java.net.URLDecoder.decode(vm.getMapEmbedUrl(), StandardCharsets.UTF_8))
                .contains("RMIT Storey Hall");
    }

    /* ------------------------- proxies ------------------------- */

    @Test
    @DisplayName("isOrganizerForEvent proxies to repository")
    void isOrganizer_proxy() {
        when(repository.isOrganizerForEvent(11L, 5)).thenReturn(true);
        assertThat(service.isOrganizerForEvent(11L,5)).isTrue();
    }

    @Test
    @DisplayName("getAvailableCapacity / decrementCapacity proxy to repository")
    void capacity_proxies() {
        when(repository.getAvailableCapacity(9)).thenReturn(12);
        assertThat(service.getAvailableCapacity(9)).isEqualTo(12);
        service.decrementCapacity(9, 2);
        verify(repository).decrementCapacity(9, 2);
    }

    @Test
    @DisplayName("getPrimaryClubForEvent / getOrganiserIdByEventId proxy")
    void club_primary_proxy() {
        when(repository.findPrimaryClubByEventId(77)).thenReturn(club(1,"ACS"));
        when(repository.getOrganiserIdByEventId(77)).thenReturn(100L);
        assertThat(service.getPrimaryClubForEvent(77).getName()).isEqualTo("ACS");
        assertThat(service.getOrganiserIdByEventId(77)).isEqualTo(100L);
    }

    /* ------------------------- update & tags ------------------------- */

    @Test
    @DisplayName("updateEventDetails -> rejects when user is not organizer")
    void updateEventDetails_notOrganizer() {
        when(repository.isOrganizerForEvent(9L, 1)).thenReturn(false);
        boolean ok = service.updateEventDetails(9L, 1, "n", "d",
                LocalDateTime.now(), "loc", 10, BigDecimal.ONE);
        assertThat(ok).isFalse();
        verify(repository, never()).updateEventDetails(anyInt(), any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("updateEventDetails -> updates and sends reschedule/price/basic + capacity notifications")
    void updateEventDetails_sendsNotifications() {
        long actor = 99L;
        int eventId = 3;

        // Organizer check passes
        when(repository.isOrganizerForEvent(actor, eventId)).thenReturn(true);

        // Before state
        var before = event(eventId, "My Event", LocalDateTime.of(2025, 1, 1, 10, 0));
        before.setCapacity(5);
        before.setPrice(new BigDecimal("25.00"));
        when(repository.findById(eventId)).thenReturn(java.util.Optional.of(before));

        // Update OK
        when(repository.updateEventDetails(eq(eventId), anyString(), anyString(),
                any(LocalDateTime.class), anyString(), any(), any()))
                .thenReturn(1);

        // RSVP users (includes actor -> should be skipped)
        when(repository.listRsvpUserIdsByEvent(eventId)).thenReturn(List.of(2L, 3L, actor));

        // Names / organiser id lookup
        when(repository.getEventNameById(eventId)).thenReturn("My Event");
        when(repository.getOrganiserIdByEventId(eventId)).thenReturn(5L);

        // Act: change date, price to free, name/desc/location, capacity to 0
        boolean ok = service.updateEventDetails(
                actor, eventId,
                "My Event v2", "New desc",
                LocalDateTime.of(2025, 2, 2, 15, 0),
                "New Hall",
                0,
                BigDecimal.ZERO
        );

        assertThat(ok).isTrue();

        // 2 RSVP users get 3 categories of notifications (reschedule, price_changed, event_updated)
        verify(notificationRepository, times(2))
                .create(eq("event_rescheduled"), anyString(), longThat(uid -> uid.equals(2L) || uid.equals(3L)));
        verify(notificationRepository, times(2))
                .create(eq("price_changed"), anyString(), longThat(uid -> uid.equals(2L) || uid.equals(3L)));
        verify(notificationRepository, times(2))
                .create(eq("event_updated"), anyString(), longThat(uid -> uid.equals(2L) || uid.equals(3L)));

        // capacity sold out message to organiserId (5L)
        verify(notificationRepository)
                .create(eq("capacity_sold_out"), anyString(), eq(5L));
    }

    @Test
    @DisplayName("replaceEventTags -> requires organiser; when allowed calls repository")
    void replaceEventTags_requiresOrganizer() {
        when(repository.isOrganizerForEvent(7L, 10)).thenReturn(false);
        assertThat(service.replaceEventTags(7L, 10, List.of("Tech"))).isFalse();
        verify(repository, never()).replaceEventTags(anyInt(), anyList());

        reset(repository);
        when(repository.isOrganizerForEvent(7L, 10)).thenReturn(true);
        assertThat(service.replaceEventTags(7L, 10, List.of("Tech","Film"))).isTrue();
        verify(repository).replaceEventTags(10, List.of("Tech","Film"));
    }

    /* ------------------------- delete ------------------------- */

    @Test
    @DisplayName("deleteEvent -> requires organiser; when deleted, notifies RSVP users except actor and clears RSVPs")
    void deleteEvent_flow() {
        long actor = 50L;
        int eventId = 77;

        when(repository.isOrganizerForEvent(actor, eventId)).thenReturn(true);
        when(repository.getEventNameById(eventId)).thenReturn("To Remove");
        when(repository.listRsvpUserIdsByEvent(eventId)).thenReturn(List.of(8L, actor)); // actor should not be notified
        when(repository.softDeleteEvent(eventId)).thenReturn(1);

        boolean ok = service.deleteEvent(actor, eventId);
        assertThat(ok).isTrue();

        verify(repository).deleteAllRsvpsForEvent(eventId);
        verify(notificationRepository).create(eq("event_deleted"), anyString(), eq(8L));
        verify(notificationRepository, never()).create(eq("event_deleted"), anyString(), eq(actor));
    }

    @Test
    @DisplayName("deleteEvent -> not organiser => false")
    void deleteEvent_reject() {
        when(repository.isOrganizerForEvent(1L, 2)).thenReturn(false);
        assertThat(service.deleteEvent(1L, 2)).isFalse();
        verify(repository, never()).softDeleteEvent(anyInt());
    }

    /* ------------------------- createEventForClub ------------------------- */

    @Test
    @DisplayName("createEventForClub -> validates organizer, name/location length, and tags must map to existing TagIDs")
    void createEvent_validation() {
        // null user
        assertThat(service.createEventForClub(null, 1, "A", "d",
                LocalDateTime.now(), "B", 10, BigDecimal.ONE,
                null, null, null, List.of("Tech"))).isNull();

        // not organizer of club
        when(clubRepository.isUserOrganizerOfClub(9L, 1)).thenReturn(false);
        assertThat(service.createEventForClub(9L, 1, "A", "d",
                LocalDateTime.now(), "B", 10, BigDecimal.ONE,
                null, null, null, List.of("Tech"))).isNull();

        // organizer but empty tags => null
        when(clubRepository.isUserOrganizerOfClub(9L, 1)).thenReturn(true);
        assertThat(service.createEventForClub(9L, 1, "A", "d",
                LocalDateTime.now(), "B", 10, BigDecimal.ONE,
                null, null, null, List.of())).isNull();

        // unknown tags (no TagID found) => null
        when(repository.findTagIdByName("Tech")).thenReturn(null);
        assertThat(service.createEventForClub(9L, 1, "A", "d",
                LocalDateTime.now(), "B", 10, BigDecimal.ONE,
                null, null, null, List.of("Tech"))).isNull();
    }

    @Test
    @DisplayName("createEventForClub -> happy path creates event, stores image if present, links club, replaces tags")
    void createEvent_happy() {
        long userId = 9L;
        int clubId = 1;
        var when = LocalDateTime.now().plusDays(2);

        when(clubRepository.isUserOrganizerOfClub(userId, clubId)).thenReturn(true);
        when(repository.findTagIdByName("Tech")).thenReturn(100L); // at least one known tag
        when(repository.createEvent(eq(userId), anyString(), any(), eq(when), anyString(), any(), any()))
                .thenReturn(555);

        byte[] img = "xyz".getBytes(StandardCharsets.UTF_8);

        Integer id = service.createEventForClub(
                userId, clubId,
                " Cool Name  ", "desc",
                when, "  Some Hall  ",
                50, BigDecimal.TEN,
                img, "image/png", "poster.png",
                List.of("Tech") // will be passed back to replaceEventTags
        );

        assertThat(id).isEqualTo(555);
        verify(repository).setEventImage(555, img, "image/png", "poster.png");
        verify(repository).linkEventToClub(clubId, 555);
        verify(repository).replaceEventTags(555, List.of("Tech"));
    }

    /* ------------------------- images + CSV ------------------------- */

    @Test
    @DisplayName("setEventImage -> ignores null/empty bytes; otherwise delegates")
    void setEventImage_behavior() {
        service.setEventImage(1, null, "ct", "f");
        service.setEventImage(1, new byte[0], "ct", "f");
        verify(repository, never()).setEventImage(anyInt(), any(), any(), any());

        byte[] data = "x".getBytes(StandardCharsets.UTF_8);
        service.setEventImage(2, data, "image/png", "f.png");
        verify(repository).setEventImage(2, data, "image/png", "f.png");
    }

    @Test
    @DisplayName("fetchEventImage proxies to repository")
    void fetchImage_proxy() {
        var img = new EventRepository.EventImage("x".getBytes(StandardCharsets.UTF_8), "image/png", "f.png");
        when(repository.fetchEventImage(9)).thenReturn(img);
        assertThat(service.fetchEventImage(9)).isEqualTo(img);
    }

    @Test
    @DisplayName("exportAttendeesCsv -> only when organizer; CSV includes header and rows with basic escaping")
    void exportCsv() {
        long userId = 7L;
        int eventId = 3;
        when(repository.isOrganizerForEvent(userId, eventId)).thenReturn(false);
        assertThat(service.exportAttendeesCsv(userId, eventId)).isNull();

        reset(repository);
        when(repository.isOrganizerForEvent(userId, eventId)).thenReturn(true);
        var rows = List.of(
                new EventRepository.AttendeeRow("Alice", "alice@example.com", 2),
                new EventRepository.AttendeeRow("Bob, Jr.", "bob@example.com", 1) // comma in name -> quoted
        );
        when(repository.listAttendeesByEvent(eventId)).thenReturn(rows);

        byte[] csv = service.exportAttendeesCsv(userId, eventId);
        String s = new String(csv, StandardCharsets.UTF_8);
        assertThat(s).startsWith("Name,Email,Quantity");
        assertThat(s).contains("Alice,alice@example.com,2");
        assertThat(s).contains("\"Bob, Jr.\",bob@example.com,1");
    }

    @Test
    @DisplayName("notifyNewEvent: notifies club members (excl. organiser) and tag users (excl. organiser), cleans tags")
    void notifyNewEvent_sendsToMembersAndTaggedUsers_excludesOrganiser_andCleansTags() {
        int eventId = 42;
        int clubId  = 7;

        // allow null in the input list
        List<String> tags = new java.util.ArrayList<>(java.util.Arrays.asList(" Tech ", "music", "tech", ""));
        tags.add(null); // service should ignore this

        when(repository.getEventNameById(eventId)).thenReturn("Launch Night");
        when(clubRepository.getClubNameById(clubId)).thenReturn("RMIT Robotics");
        when(repository.getOrganiserIdByEventId(eventId)).thenReturn(2L);

        when(clubRepository.listMemberIdsByClub(clubId)).thenReturn(List.of(1L, 2L, 3L, 99L));

        // stub with anyList, verify exact cleaned list later
        when(repository.listUserIdsWithAnyTags(anyList())).thenReturn(List.of(9L, 2L, 33L));

        service.notifyNewEvent(eventId, clubId, tags);

        // members (exclude organiser 2L) – message includes club suffix
        verify(notificationRepository).create(eq("new_event"), contains("From club 'RMIT Robotics'."), eq(1L));
        verify(notificationRepository).create(eq("new_event"), anyString(), eq(3L));
        verify(notificationRepository).create(eq("new_event"), anyString(), eq(99L));
        verify(notificationRepository, never()).create(eq("new_event"), anyString(), eq(2L));

        // tag users (exclude organiser 2L) – base message (no club suffix)
        verify(notificationRepository).create(eq("new_event_tag"), contains("New event 'Launch Night' was posted."), eq(9L));
        verify(notificationRepository).create(eq("new_event_tag"), contains("New event 'Launch Night' was posted."), eq(33L));
        verify(notificationRepository, never()).create(eq("new_event_tag"), anyString(), eq(2L));

        // cleaned & deduped tags are used
        verify(repository).listUserIdsWithAnyTags(eq(List.of("tech", "music")));

        verify(clubRepository).listMemberIdsByClub(clubId);
        verify(repository, times(2)).getOrganiserIdByEventId(eventId);
        verify(repository).getEventNameById(eventId);
        verify(clubRepository).getClubNameById(clubId);

        verifyNoMoreInteractions(notificationRepository);
    }

    @BeforeAll
    static void loadEnv() {
        Dotenv dotenv = Dotenv.configure().load();
        dotenv.entries().forEach(entry -> System.setProperty(entry.getKey(), entry.getValue()));
    }
}
