package au.edu.rmit.sept.webapp.event.repositories;

import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.models.EventStatusModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@Import(EventRepository.class)   // register custom repo
@ActiveProfiles("test")
class EventRepositoryTest {

    @Autowired
    private EventRepository eventRepository;

    @Test
    @DisplayName("findById retrieves seeded event")
    void findById_seededEvent_exists() {
        Optional<EventModel> result = eventRepository.findById(1); // seeded RUSU End of Semester Party
        assertThat(result).isPresent();
        assertThat(result.get().getName()).contains("RUSU End of Semester Party");
    }

    @Test
    @DisplayName("getAvailableCapacity subtracts RSVP count from capacity")
    void getAvailableCapacity_correctCalculation() {
        // EventID=1: capacity 400, RSVPs (UserIDs 2 + 3 + 7) = 3
        int available = eventRepository.getAvailableCapacity(1);
        assertThat(available).isEqualTo(397);
    }

    @Test
    @DisplayName("decrementCapacity lowers capacity but never below zero")
    void decrementCapacity_cannotGoNegative() {
        // EventID=2 seeded capacity = 120 - 3 rsvps
        eventRepository.decrementCapacity(2, 100);
        int afterFirst = eventRepository.getAvailableCapacity(2);
        assertThat(afterFirst).isEqualTo(17);

        // decrement way more than left
        eventRepository.decrementCapacity(2, 200);
        int afterSecond = eventRepository.getAvailableCapacity(2);
        assertThat(afterSecond).isZero();
    }

    @Test
    @DisplayName("findAllVisible only returns active, future events")
    void findAllVisible_returnsActiveFuture() {
        List<EventModel> results = eventRepository.findAllVisible();
        assertThat(results).isNotEmpty();
        assertThat(results).allSatisfy(e -> {
            assertThat(e.getStatus()).isNotEqualTo("deleted");
            assertThat(e.getDate()).isAfterOrEqualTo(java.time.LocalDateTime.now());
        });
    }

    @Test
    @DisplayName("search returns events by keyword match in name/desc/location")
    void search_byKeyword() {
        List<EventModel> results = eventRepository.search("hackathon", null, null, null);
        assertThat(results).extracting(EventModel::getName)
                .anyMatch(name -> name.toLowerCase().contains("hackathon"));
    }

    @Test
    @DisplayName("search filters by price = free")
    void search_filterFreeEvents() {
        List<EventModel> results = eventRepository.search(null, null, "free", null);
        assertThat(results).allSatisfy(e -> {
            if (e.getPrice() != null) {
                assertThat(e.getPrice()).isEqualByComparingTo(BigDecimal.ZERO);
            }
        });
    }

    @Test
    @DisplayName("findTagsByEventId returns all tags for an event")
    void findTagsByEventId_returnsTags() {
        List<String> tags = eventRepository.findTagsByEventId(1); // Event 1 has Music + Culture
        assertThat(tags).contains("Music", "Culture");
    }

    @Test
    @DisplayName("findPrimaryClubByEventId returns first linked club")
    void findPrimaryClubByEventId_returnsClub() {
        var club = eventRepository.findPrimaryClubByEventId(1); // ClubID=1 linked to EventID=1
        assertThat(club).isNotNull();
        assertThat(club.getName()).contains("Aerospace Engineering Student Association");
    }

    @Test
    @DisplayName("countMembersForClub counts all members of a club")
    void countMembersForClub_returnsCorrectCount() {
        int members = eventRepository.countMembersForClub(1); // seeded ClubID=1 has organiser + members
        assertThat(members).isGreaterThan(1);
    }

    @Test
    @DisplayName("findMoreEvents excludes the given event ID and returns others")
    void findMoreEvents_excludesGivenEvent() {
        List<EventModel> results = eventRepository.findMoreEvents(1, 5);
        assertThat(results).isNotEmpty();
        assertThat(results).noneMatch(e -> e.getEventId() == 1);
        assertThat(results.size()).isLessThanOrEqualTo(5);
    }

    @Test
    @DisplayName("findHighlightedByUser returns events matching user’s tags")
    void findHighlightedByUser_matchesUserTags() {
        // UserID=1 has tags Tech + Film (from data.sql), should match events with those tags
        List<EventModel> results = eventRepository.findHighlightedByUser(1, 5);
        assertThat(results).isNotEmpty();
    }

    @Test
    @DisplayName("findUpcoming returns future events up to the given limit")
    void findUpcoming_limitsResults() {
        List<EventModel> results = eventRepository.findUpcoming(3);
        assertThat(results).hasSizeLessThanOrEqualTo(3);
        assertThat(results).allSatisfy(e ->
                assertThat(e.getDate()).isAfter(java.time.LocalDateTime.now()));
    }

    @Test
    @DisplayName("searchTopN returns results for matching keyword")
    void searchTopN_returnsResults() {
        List<EventModel> results = eventRepository.searchTopN("music", 3);
        assertThat(results).isNotEmpty();
        assertThat(results.size()).isLessThanOrEqualTo(3);
    }

    @Test
    @DisplayName("searchTopN returns empty list when query is blank")
    void searchTopN_blankQuery_returnsEmpty() {
        List<EventModel> results = eventRepository.searchTopN(" ", 5);
        assertThat(results).isEmpty();
    }

    @Test
    @DisplayName("findTrending returns events ordered by popularity")
    void findTrending_returnsEvents() {
        List<EventModel> results = eventRepository.findTrending(5);
        assertThat(results).isNotEmpty();
        assertThat(results.size()).isLessThanOrEqualTo(5);
    }

    @Test
    @DisplayName("findUpcomingForUser returns only future RSVPs")
    void findUpcomingForUser_returnsFutureEvents() {
        List<EventModel> results = eventRepository.findUpcomingForUser(1); // seeded user RSVPs
        assertThat(results).isNotEmpty();
        assertThat(results).allSatisfy(e ->
                assertThat(e.getDate()).isAfterOrEqualTo(java.time.LocalDateTime.now()));
    }

    @Test
    @DisplayName("findPastForUser returns only past RSVPs")
    void findPastForUser_returnsPastEvents() {
        List<EventModel> results = eventRepository.findPastForUser(1); // seeded RSVPs, some past
        assertThat(results).allSatisfy(e ->
                assertThat(e.getDate()).isBefore(java.time.LocalDateTime.now()));
    }

    @Test
    @DisplayName("search filters by category = culture")
    void search_filterByCategory() {
        List<EventModel> results = eventRepository.search(null, "Culture", null, null);
        assertThat(results).isNotEmpty();
        assertThat(results).allMatch(e ->
                eventRepository.findTagsByEventId(e.getEventId()).contains("Culture"));
    }

    @Test
    @DisplayName("search filters by price = paid")
    void search_filterPaidEvents() {
        List<EventModel> results = eventRepository.search(null, null, "paid", null);

        for (EventModel e : results) {
            assertThat(e.getPrice()).isNotNull();
            assertThat(e.getPrice().compareTo(BigDecimal.ZERO)).isGreaterThan(0);
        }
    }

    @Test
    @DisplayName("search filters by dates = today")
    void search_filterByToday() {
        List<EventModel> results = eventRepository.search(null, null, null, "today");
        assertThat(results).allSatisfy(e ->
                e.getDate().toLocalDate().isEqual(java.time.LocalDate.now()));
    }

    @Test
    @DisplayName("search filters by dates = week")
    void search_filterByWeek() {
        List<EventModel> results = eventRepository.search(null, null, null, "week");

        for (EventModel e : results) {
            assertThat(e.getDate().toLocalDate())
                    .isBeforeOrEqualTo(java.time.LocalDate.now().plusDays(7));
        }
    }

    @Test
    @DisplayName("search filters by dates = month")
    void search_filterByMonth() {
        List<EventModel> results = eventRepository.search(null, null, null, "month");
        assertThat(results).allSatisfy(e ->
                e.getDate().getMonth().equals(java.time.LocalDate.now().getMonth()));
    }

    @Test
    @DisplayName("save inserts a new event that can be retrieved by search")
    void save_insertsNewEvent() {
        EventModel event = new EventModel();
        event.setOrganiser(1); // valid existing user
        event.setName("JUnit Save Event");
        event.setDescription("Testing save()");
        event.setDate(java.time.LocalDateTime.now().plusDays(5));
        event.setLocation("Test Hall");
        event.setCapacity(42);
        event.setPrice(BigDecimal.valueOf(15.0));
        event.setStatus(EventStatusModel.ACTIVE);
        event.setImageUrl("/images/test-save.png");

        eventRepository.save(event);

        // Verify via search by name (since ID isn't set)
        List<EventModel> found = eventRepository.search("JUnit Save Event", null, null, null);
        assertThat(found).isNotEmpty();
        assertThat(found.get(0).getDescription()).isEqualTo("Testing save()");
    }

}
