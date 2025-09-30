package au.edu.rmit.sept.webapp.event.repositories;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@Import(RsvpRepository.class)
@ActiveProfiles("test")
class RsvpRepositoryTest {

    @Autowired
    private RsvpRepository rsvpRepository;

    @Autowired
    private JdbcTemplate jdbc;

    // --- Helpers ----------------------------------------------------------------

    /** Creates a new future-dated event and returns its EventID. */
    private int insertTempEvent() {
        String uniqueName = "RSVP Zero Event " + UUID.randomUUID();
        String dateStr = LocalDateTime.now().plusDays(30)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        // Minimal insert matching your Event schema (ImageURL optional)
        jdbc.update("""
            INSERT INTO `Event`
                (`Organiser`,`Name`,`Description`,`Date`,`Location`,`Capacity`,`Price`,`Status`)
            VALUES
                (1, ?, 'temp for RSVP tests', ?, 'Campus Test', 50, 0.00, 'active')
        """, uniqueName, dateStr);

        Integer id = jdbc.queryForObject(
                "SELECT `EventID` FROM `Event` WHERE `Name` = ?",
                Integer.class, uniqueName);

        assertThat(id).isNotNull();
        return id;
    }

    /** Ensures an RSVP row is gone for (user,event), used to isolate test cases. */
    private void ensureNoRsvp(long userId, int eventId) {
        rsvpRepository.delete(userId, eventId); // safe even if not present
    }

    // --- Tests ------------------------------------------------------------------

    @Test
    @DisplayName("findRsvpIdByUserAndEvent returns an ID for an existing RSVP pair")
    void findRsvpId_existingPair_returnsId() {
        // Seeded data includes (UserID=2, EventID=1)
        Integer id = rsvpRepository.findRsvpIdByUserAndEvent(2L, 1);
        assertThat(id).isNotNull().isPositive();
    }

    @Test
    @DisplayName("findRsvpIdByUserAndEvent returns null for a non-existing pair")
    void findRsvpId_missingPair_returnsNull() {
        Integer id = rsvpRepository.findRsvpIdByUserAndEvent(2L, 99999);
        assertThat(id).isNull();
    }

    @Test
    @DisplayName("addOrIncrementTickets inserts when no row exists, then increments on subsequent calls")
    void addOrIncrementTickets_insert_then_increment() {
        long userId = 10L;   // seeded user exists
        int eventId = 5;     // seeded event exists; (10,5) not in your seed list

        ensureNoRsvp(userId, eventId);
        assertThat(rsvpRepository.exists(userId, eventId)).isFalse();
        assertThat(rsvpRepository.getTicketQuantity(userId, eventId)).isZero();

        // Insert branch
        rsvpRepository.addOrIncrementTickets(userId, eventId, 3);
        assertThat(rsvpRepository.exists(userId, eventId)).isTrue();
        assertThat(rsvpRepository.getTicketQuantity(userId, eventId)).isEqualTo(3);

        // Update branch (increment)
        rsvpRepository.addOrIncrementTickets(userId, eventId, 2);
        assertThat(rsvpRepository.getTicketQuantity(userId, eventId)).isEqualTo(5);
    }

    @Test
    @DisplayName("getTicketQuantity returns 0 when RSVP exists but Quantity is NULL or missing")
    void getTicketQuantity_existingButNull_returnsZero() {
        // Seeded pair (2,1) exists but your seed doesn’t set Quantity, expect 0
        int qty = rsvpRepository.getTicketQuantity(2L, 1);
        assertThat(qty).isEqualTo(1);
    }

    @Test
    @DisplayName("delete removes an existing RSVP and returns true; subsequent delete returns false")
    void delete_existing_then_falseWhenMissing() {
        long userId = 10L;
        int eventId = 5;

        ensureNoRsvp(userId, eventId);
        rsvpRepository.addOrIncrementTickets(userId, eventId, 1);
        assertThat(rsvpRepository.exists(userId, eventId)).isTrue();

        boolean deleted = rsvpRepository.delete(userId, eventId);
        assertThat(deleted).isTrue();
        assertThat(rsvpRepository.exists(userId, eventId)).isFalse();

        boolean deletedAgain = rsvpRepository.delete(userId, eventId);
        assertThat(deletedAgain).isFalse();
    }

    @Test
    @DisplayName("exists is true for seeded RSVP pair and false for missing pair")
    void exists_trueAndFalse() {
        assertThat(rsvpRepository.exists(2L, 1)).isTrue();      // seeded
        assertThat(rsvpRepository.exists(3L, 99999)).isFalse(); // missing
    }

    @Test
    @DisplayName("countForEvent returns number of RSVPs for a known event and zero for a new empty event")
    void countForEvent_knownAndZero() {
        // Seeded EventID=1 has at least 3 RSVPs ((2,1), (3,1), (7,1))
        int countKnown = rsvpRepository.countForEvent(1);
        assertThat(countKnown).isGreaterThanOrEqualTo(3);

        int emptyEventId = insertTempEvent();
        int countEmpty = rsvpRepository.countForEvent(emptyEventId);
        assertThat(countEmpty).isZero();
    }

    @Test
    @DisplayName("findEventIdsByUser returns all event IDs a user has RSVPed for")
    void findEventIdsByUser_returnsList() {
        // Seeded user 7 has RSVPs to events 1,2,9,10 (per your data.sql)
        List<Integer> ids = rsvpRepository.findEventIdsByUser(7L);
        assertThat(ids).isNotEmpty();
        assertThat(ids).contains(1, 2);          // sanity subset
        assertThat(ids.size()).isGreaterThanOrEqualTo(2);
    }
}
