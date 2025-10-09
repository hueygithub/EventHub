package au.edu.rmit.sept.webapp.event.repositories;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.models.EventStatusModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.PreparedStatementSetter;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.KeyHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for EventRepository using a mocked JdbcTemplate.
 * No database required; focuses on SQL calls, parameters, and control flow.
 */
class EventRepositoryUnitTest {

    @Mock
    JdbcTemplate jdbc;

    @Captor
    ArgumentCaptor<String> sqlCaptor;

    @Captor
    ArgumentCaptor<Object[]> argsArrayCaptor;

    EventRepository repo; // often spied when we want to stub helper methods

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        // Use a spy so we can stub helper methods like findTagIdByName when needed
        repo = Mockito.spy(new EventRepository(jdbc));
    }

    private static EventModel ev(int id, String name) {
        EventModel e = new EventModel();
        e.setEventId(id);
        e.setName(name);
        e.setDate(LocalDateTime.now().plusDays(1));
        e.setStatus(EventStatusModel.ACTIVE);
        return e;
    }

    /* ----------------------- Basic capacity helpers ----------------------- */

    @Test
    @DisplayName("getAvailableCapacity = max(0, capacity - rsvpCount)")
    void getAvailableCapacity_basic() {
        when(jdbc.queryForObject(eq("SELECT Capacity FROM event WHERE EventID = ?"),
                eq(Integer.class), eq(10)))
                .thenReturn(50);
        when(jdbc.queryForObject(eq("SELECT COUNT(*) FROM rsvp WHERE EventID = ?"),
                eq(Integer.class), eq(10)))
                .thenReturn(3);

        int available = repo.getAvailableCapacity(10);
        assertThat(available).isEqualTo(47);
    }

    @Test
    @DisplayName("getAvailableCapacity floors at 0 and handles nulls")
    void getAvailableCapacity_edgeCases() {
        // capacity null -> 0
        when(jdbc.queryForObject(anyString(), eq(Integer.class), anyInt()))
                .thenReturn(null);

        int available = repo.getAvailableCapacity(99);
        assertThat(available).isZero();

        // capacity small, rsvp big -> 0
        when(jdbc.queryForObject(eq("SELECT Capacity FROM event WHERE EventID = ?"),
                eq(Integer.class), eq(5)))
                .thenReturn(2);
        when(jdbc.queryForObject(eq("SELECT COUNT(*) FROM rsvp WHERE EventID = ?"),
                eq(Integer.class), eq(5)))
                .thenReturn(10);

        available = repo.getAvailableCapacity(5);
        assertThat(available).isZero();
    }

    @Test
    @DisplayName("decrementCapacity issues UPDATE with non-negative floor SQL")
    void decrementCapacity_updates() {
        when(jdbc.update(anyString(), anyInt(), anyInt())).thenReturn(1);

        repo.decrementCapacity(7, 3);

        verify(jdbc).update(eq("UPDATE event SET Capacity = GREATEST(0, Capacity - ?) WHERE EventID = ?"),
                eq(3), eq(7));
    }

    /* ----------------------- Create & link ----------------------- */

    @Test
    @DisplayName("createEvent returns generated key from KeyHolder")
    void createEvent_returnsGeneratedId() {
        // Simulate KeyHolder population
        doAnswer(inv -> {
            KeyHolder kh = inv.getArgument(1);
            // the PreparedStatement is created with new String[]{"EventID"}
            // put a map entry with that key so getKey() resolves
            kh.getKeyList().add(Map.of("EventID", 123));
            return 1;
        }).when(jdbc).update(any(PreparedStatementCreator.class), any(KeyHolder.class));

        Integer id = repo.createEvent(1L, "Name", "Desc",
                LocalDateTime.now().plusDays(3), "Loc", 10, BigDecimal.TEN);

        assertThat(id).isEqualTo(123);
        verify(jdbc).update(any(PreparedStatementCreator.class), any(KeyHolder.class));
    }

    @Test
    @DisplayName("linkEventToClub calls INSERT and returns update count")
    void linkEventToClub_inserts() {
        when(jdbc.update(anyString(), anyInt(), anyInt())).thenReturn(1);

        int rows = repo.linkEventToClub(5, 9);

        assertThat(rows).isEqualTo(1);
        verify(jdbc).update(eq("INSERT INTO clubevent (ClubID, EventID) VALUES (?, ?)"), eq(5), eq(9));
    }

    /* ----------------------- Search / list ----------------------- */

    @Test
    @DisplayName("findAllVisible delegates to jdbc.query with rowMapper")
    void findAllVisible_basic() {
        List<EventModel> expected = List.of(ev(1, "A"), ev(2, "B"));
        when(jdbc.query(anyString(), any(RowMapper.class))).thenReturn(expected);

        List<EventModel> result = repo.findAllVisible();

        assertThat(result).isEqualTo(expected);
        verify(jdbc).query(sqlCaptor.capture(), any(RowMapper.class));
        assertThat(sqlCaptor.getValue()).contains("FROM `event` e");
    }

    @Test
    @DisplayName("search builds SQL and passes args array correctly")
    void search_buildsSql_andArgs() {
        List<EventModel> expected = List.of(ev(10, "Hackathon"));
        when(jdbc.query(anyString(), any(Object[].class), any(RowMapper.class))).thenReturn(expected);

        List<EventModel> result = repo.search("ha", "Tech", "free", "week");

        assertThat(result).isEqualTo(expected);

        verify(jdbc).query(sqlCaptor.capture(), argsArrayCaptor.capture(), any(RowMapper.class));
        String sql = sqlCaptor.getValue();
        Object[] args = argsArrayCaptor.getValue();

        assertThat(sql).contains("LOWER(e.`Name`) LIKE ?"); // q condition present
        assertThat(sql).contains("AND EXISTS (");           // tag/category join
        assertThat(sql).contains("e.`Price` IS NULL OR e.`Price` = 0"); // free price filter
        assertThat(sql).contains("TIMESTAMPADD(DAY, 7, CURRENT_DATE)"); // 'week' filter
        assertThat(sql).contains("ORDER BY e.`Date` ASC");

        // 4 LIKE args + category
        assertThat(args).hasSize(5);
    }

    @Test
    @DisplayName("findById delegates to jdbc.query(..., rowMapper, id)")
    void findById_basic() {
        when(jdbc.query(anyString(), any(RowMapper.class), eq(42)))
                .thenReturn(List.of(ev(42, "Event 42")));

        var found = repo.findById(42);
        assertThat(found).isPresent();
        assertThat(found.get().getEventId()).isEqualTo(42);
    }

    @Test
    @DisplayName("findTagsByEventId returns tag list")
    void findTagsByEventId_basic() {
        when(jdbc.query(anyString(), any(RowMapper.class), eq(7)))
                .thenReturn(List.of("Music", "Tech"));

        var tags = repo.findTagsByEventId(7);
        assertThat(tags).containsExactly("Music", "Tech");
    }

    /* ----------------------- Tags replace ----------------------- */

    @Test
    @DisplayName("replaceEventTags inserts only known, distinct tags and clears first")
    void replaceEventTags_insertsKnownDistinct() {
        int eventId = 42;

        // DELETE existing links
        when(jdbc.update(startsWith("DELETE FROM `eventtag`"), eq(eventId)))
                .thenReturn(1);

        // Tag ID lookups: stub only the known ones; unknowns fall back to Mockito default (null)
        when(jdbc.queryForObject(startsWith("SELECT `TagID`"), eq(Long.class), eq("Music")))
                .thenReturn(101L);
        when(jdbc.queryForObject(startsWith("SELECT `TagID`"), eq(Long.class), eq("Tech")))
                .thenReturn(202L);

        // INSERT new links — IMPORTANT: match the whole varargs array
        when(jdbc.update(contains("INSERT INTO `eventtag`"), any(Object[].class)))
                .thenReturn(1);

        // duplicates + unknown + blank -> should insert only Music and Tech once each
        int inserted = repo.replaceEventTags(eventId, List.of("Music", "Tech", "Tech", "Unknown", "  "));

        assertThat(inserted).isEqualTo(2);

        verify(jdbc).update(startsWith("DELETE FROM `eventtag`"), eq(eventId));
        verify(jdbc, times(2)).update(contains("INSERT INTO `eventtag`"), any(Object[].class));
        verify(jdbc, atLeastOnce()).queryForObject(startsWith("SELECT `TagID`"), eq(Long.class), any());
        verifyNoMoreInteractions(jdbc);
    }

    /* ----------------------- Clubs / organisers ----------------------- */

    @Test
    @DisplayName("findPrimaryClubByEventId returns first row mapped to ClubModel")
    void findPrimaryClubByEventId_basic() {
        ClubModel c = new ClubModel();
        c.setClubId(99);
        c.setName("RMIT Club");
        c.setDescription("desc");
        when(jdbc.query(anyString(), any(RowMapper.class), eq(77)))
                .thenReturn(List.of(c));

        var club = repo.findPrimaryClubByEventId(77);
        assertThat(club).isNotNull();
        assertThat(club.getClubId()).isEqualTo(99);
    }

    @Test
    @DisplayName("findEventIdsByClub uses queryForList and returns IDs")
    void findEventIdsByClub_basic() {
        when(jdbc.queryForList(anyString(), eq(Integer.class), eq(5)))
                .thenReturn(List.of(1, 2, 3));

        var ids = repo.findEventIdsByClub(5);
        assertThat(ids).containsExactly(1, 2, 3);
    }

    @SuppressWarnings("deprecation")
    @Test
    @DisplayName("findOrganizedEventIdsForUser builds IN clause correctly")
    void findOrganizedEventIdsForUser_inClause() {
        when(jdbc.queryForList(anyString(), any(Object[].class), eq(Integer.class)))
                .thenReturn(List.of(10, 30));

        var ids = repo.findOrganizedEventIdsForUser(7L, List.of(10, 20, 30));
        assertThat(ids).containsExactly(10, 30);

        verify(jdbc).queryForList(sqlCaptor.capture(), argsArrayCaptor.capture(), eq(Integer.class));
        String sql = sqlCaptor.getValue();
        Object[] args = argsArrayCaptor.getValue();

        // 3 placeholders for 3 eventIds
        assertThat(sql).contains("IN (?,?,?)");

        // dynamic check
        long qmCount = sql.substring(sql.indexOf("IN ("))
                .chars().filter(ch -> ch == '?').count();
        assertThat(qmCount).isEqualTo(3);

        // Args order: userId first, then all eventIds
        assertThat(args).hasSize(4);
        assertThat(args[0]).isEqualTo(7L);
        assertThat(args[1]).isEqualTo(10);
        assertThat(args[2]).isEqualTo(20);
        assertThat(args[3]).isEqualTo(30);
    }

    @Test
    @DisplayName("countMembersForClub delegates to queryForObject and returns 0 for null")
    void countMembersForClub_basic() {
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq(12))).thenReturn(5);
        assertThat(repo.countMembersForClub(12)).isEqualTo(5);

        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq(13))).thenReturn(null);
        assertThat(repo.countMembersForClub(13)).isZero();
    }

    /* ----------------------- Finders with rowMapper ----------------------- */

    @Test
    @DisplayName("findMoreEvents / findHighlightedByUser / findUpcoming * delegates to jdbc.query")
    void listQueries_delegate() {
        List<EventModel> list = List.of(ev(1, "A"));
        when(jdbc.query(anyString(), any(RowMapper.class), anyInt(), anyInt())).thenReturn(list);
        when(jdbc.query(anyString(), any(RowMapper.class), anyLong(), anyInt())).thenReturn(list);
        when(jdbc.query(anyString(), any(RowMapper.class), anyInt())).thenReturn(list);

        assertThat(repo.findMoreEvents(5, 2)).isEqualTo(list);
        assertThat(repo.findHighlightedByUser(9, 3)).isEqualTo(list);
        assertThat(repo.findUpcoming(4)).isEqualTo(list);
    }

    @Test
    @DisplayName("searchTopN returns empty when q blank, otherwise delegates")
    void searchTopN_paths() {
        assertThat(repo.searchTopN("   ", 3)).isEmpty();

        List<EventModel> list = List.of(ev(3, "M"));
        when(jdbc.query(anyString(), any(RowMapper.class), any(), any(), any(), any(), anyInt()))
                .thenReturn(list);

        assertThat(repo.searchTopN("music", 3)).isEqualTo(list);
    }

    @Test
    @DisplayName("findTrending delegates to jdbc.query(limit)")
    void findTrending_basic() {
        List<EventModel> list = List.of(ev(8, "T"));
        when(jdbc.query(anyString(), any(RowMapper.class), anyInt())).thenReturn(list);

        assertThat(repo.findTrending(5)).isEqualTo(list);
    }

    @Test
    @DisplayName("findUpcomingForUser / findPastForUser delegate to jdbc.query(user)")
    void userSpecificLists_delegate() {
        List<EventModel> list = List.of(ev(5, "U"));
        when(jdbc.query(anyString(), any(RowMapper.class), anyLong())).thenReturn(list);

        assertThat(repo.findUpcomingForUser(1L)).isEqualTo(list);
        assertThat(repo.findPastForUser(1L)).isEqualTo(list);
    }

    @Test
    @DisplayName("findUpcomingEventsForClub delegates to jdbc.query(clubId)")
    void findUpcomingEventsForClub_basic() {
        List<EventModel> list = List.of(ev(2, "C"));
        when(jdbc.query(anyString(), any(RowMapper.class), anyInt())).thenReturn(list);

        assertThat(repo.findUpcomingEventsForClub(7)).isEqualTo(list);
    }

    /* ----------------------- Organizer / updates ----------------------- */

    @Test
    @DisplayName("isOrganizerForEvent returns true on 1, false on exceptions")
    void isOrganizerForEvent_paths() {
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq(55), eq(9L))).thenReturn(1);
        assertThat(repo.isOrganizerForEvent(9L, 55)).isTrue();

        when(jdbc.queryForObject(anyString(), eq(Integer.class), anyInt(), anyLong()))
                .thenThrow(new RuntimeException("boom"));
        assertThat(repo.isOrganizerForEvent(9L, 55)).isFalse();
    }

    @Test
    @DisplayName("updateEventDetails/softDeleteEvent call jdbc.update and return counts")
    void updates_basic() {
        when(jdbc.update(anyString(), any(), any(), any(), any(), any(), any(), anyInt())).thenReturn(2);
        when(jdbc.update(eq("UPDATE event SET Status = 'deleted' WHERE EventID = ?"), eq(10))).thenReturn(1);

        int upd = repo.updateEventDetails(3, "n", "d",
                LocalDateTime.now(), "loc", 100, BigDecimal.TEN);
        int del = repo.softDeleteEvent(10);

        assertThat(upd).isEqualTo(2);
        assertThat(del).isEqualTo(1);
    }

    /* ----------------------- RSVPs & names ----------------------- */

    @Test
    @DisplayName("listRsvpUserIdsByEvent delegates to jdbc.query with mapper")
    void listRsvpUserIdsByEvent_basic() {
        when(jdbc.query(anyString(), any(RowMapper.class), eq(6)))
                .thenReturn(List.of(1L, 2L));

        var ids = repo.listRsvpUserIdsByEvent(6);
        assertThat(ids).containsExactly(1L, 2L);
    }

    @Test
    @DisplayName("deleteAllRsvpsForEvent delegates to jdbc.update")
    void deleteAllRsvpsForEvent_basic() {
        when(jdbc.update(anyString(), eq(4))).thenReturn(3);
        assertThat(repo.deleteAllRsvpsForEvent(4)).isEqualTo(3);
    }

    @Test
    @DisplayName("getEventNameById returns name or null on exception")
    void getEventNameById_paths() {
        when(jdbc.queryForObject(anyString(), eq(String.class), eq(3))).thenReturn("Name");
        assertThat(repo.getEventNameById(3)).isEqualTo("Name");

        when(jdbc.queryForObject(anyString(), eq(String.class), eq(9)))
                .thenThrow(new RuntimeException("not found"));
        assertThat(repo.getEventNameById(9)).isNull();
    }

    /* ----------------------- Tags -> user IDs ----------------------- */

    @Test
    @DisplayName("listUserIdsWithAnyTags lowercases names and binds placeholders")
    void listUserIdsWithAnyTags_bindsAndReturns() {
        // Return a small list
        when(jdbc.query(anyString(), any(Object[].class), any(RowMapper.class)))
                .thenReturn(List.of(1L, 3L));

        var result = repo.listUserIdsWithAnyTags(List.of("Tech", "Film"));

        assertThat(result).containsExactly(1L, 3L);
        verify(jdbc).query(sqlCaptor.capture(), argsArrayCaptor.capture(), any(RowMapper.class));
        assertThat(sqlCaptor.getValue()).contains("IN (?,?)"); // 2 placeholders
        Object[] args = argsArrayCaptor.getValue();
        assertThat(args).containsExactly("tech", "film");
    }

    /* ----------------------- Binary image & CSV helpers ----------------------- */

    @Test
    @DisplayName("setEventImage delegates to update and returns count")
    void setEventImage_basic() {
        when(jdbc.update(anyString(), any(byte[].class), anyString(), anyString(), anyInt()))
                .thenReturn(1);

        int n = repo.setEventImage(7, new byte[]{1,2}, "image/png", "x.png");
        assertThat(n).isEqualTo(1);
    }

    @Test
    @DisplayName("fetchEventImage returns null or image via ResultSetExtractor path")
    void fetchEventImage_paths() {
        // Return null path
        when(jdbc.query(anyString(), any(PreparedStatementSetter.class), any(ResultSetExtractor.class)))
                .thenReturn(null);
        assertThat(repo.fetchEventImage(9)).isNull();

        // Return image object path directly (Mockito allows generic return)
        EventRepository.EventImage img = new EventRepository.EventImage(new byte[]{1,2,3}, "image/jpeg", "a.jpg");
        when(jdbc.query(anyString(), any(PreparedStatementSetter.class), any(ResultSetExtractor.class)))
                .thenReturn(img);

        assertThat(repo.fetchEventImage(9)).isNotNull();
        assertThat(repo.fetchEventImage(9).contentType()).isEqualTo("image/jpeg");
    }

    @Test
    @DisplayName("findEventsStartingSoon delegates to jdbc.query with PreparedStatementSetter")
    void findEventsStartingSoon_basic() {
        Map<String,Object> row = new HashMap<>();
        row.put("eventId", 1);
        row.put("name", "Soon");
        when(jdbc.query(anyString(), any(PreparedStatementSetter.class), any(RowMapper.class)))
                .thenReturn(List.of(row));

        var list = repo.findEventsStartingSoon(6);
        assertThat(list).hasSize(1);
        assertThat(list.get(0).get("name")).isEqualTo("Soon");
    }

    @Test
    @DisplayName("getOrganiserIdByEventId returns OrganiserId when row exists")
    void getOrganiserIdByEventId_basic() {
        when(jdbc.queryForObject(
                eq("SELECT Organiser FROM event WHERE EventID = ?"),
                eq(Long.class),
                eq(1)))
                .thenReturn(1L);

        Long organiserId = repo.getOrganiserIdByEventId(1);

        assertThat(organiserId).isEqualTo(1L);
        verify(jdbc).queryForObject(
                eq("SELECT Organiser FROM event WHERE EventID = ?"),
                eq(Long.class),
                eq(1));
    }
}
