package au.edu.rmit.sept.webapp.event.repositories;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@Import(RsvpRepository.class)
@ActiveProfiles("test")
class RsvpRepositoryTest {

    @Autowired JdbcTemplate jdbc;
    @Autowired RsvpRepository repo;

    private long userId;
    private int  eventId;
    private long otherUserId;
    private int  otherEventId;

    @BeforeEach
    void setUp() {
        // Create a user
        String email = "rsvp.tester+" + System.nanoTime() + "@example.com";
        jdbc.update("INSERT INTO users (Name, Email, Password) VALUES (?,?,?)",
                "RSVP Tester", email, "{noop}pw");
        userId = jdbc.queryForObject("SELECT UserID FROM users WHERE Email = ?", Long.class, email);

        // Create another user (used in a couple tests)
        String email2 = "rsvp.other+" + System.nanoTime() + "@example.com";
        jdbc.update("INSERT INTO users (Name, Email, Password) VALUES (?,?,?)",
                "Other User", email2, "{noop}pw");
        otherUserId = jdbc.queryForObject("SELECT UserID FROM users WHERE Email = ?", Long.class, email2);

        // Create an event (organiser = userId)
        String name = "Test Event " + System.nanoTime();
        jdbc.update("""
            INSERT INTO event (Organiser, Name, Description, Date, Location, Capacity, Price, Status)
            VALUES (?,?,?,?,?,?,?,?)
        """, userId, name, "desc", LocalDateTime.now().plusDays(1),
                "Test Hall", 50, BigDecimal.ZERO, "active");
        eventId = jdbc.queryForObject("SELECT EventID FROM event WHERE Name = ?", Integer.class, name);

        // Create another event too
        String name2 = "Test Event " + System.nanoTime() + " B";
        jdbc.update("""
            INSERT INTO event (Organiser, Name, Description, Date, Location, Capacity, Price, Status)
            VALUES (?,?,?,?,?,?,?,?)
        """, userId, name2, "desc", LocalDateTime.now().plusDays(2),
                "Test Hall 2", 99, BigDecimal.TEN, "active");
        otherEventId = jdbc.queryForObject("SELECT EventID FROM event WHERE Name = ?", Integer.class, name2);
    }

    @Test
    @DisplayName("findRsvpIdByUserAndEvent returns null when not present, then id after insert")
    void findRsvpIdByUserAndEvent_basic() {
        assertThat(repo.findRsvpIdByUserAndEvent(userId, eventId)).isNull();

        // Insert one RSVP
        jdbc.update("INSERT INTO rsvp (UserID, EventID, Quantity) VALUES (?,?,?)",
                userId, eventId, 1);

        Integer id = repo.findRsvpIdByUserAndEvent(userId, eventId);
        assertThat(id).isNotNull();
    }

    @Test
    @DisplayName("addOrIncrementTickets inserts when missing, then increments quantity on subsequent call")
    void addOrIncrementTickets_insertThenIncrement() {
        // none yet
        assertThat(repo.getTicketQuantity(userId, eventId)).isZero();

        // insert
        repo.addOrIncrementTickets(userId, eventId, 2);
        assertThat(repo.getTicketQuantity(userId, eventId)).isEqualTo(2);

        // increment
        repo.addOrIncrementTickets(userId, eventId, 3);
        assertThat(repo.getTicketQuantity(userId, eventId)).isEqualTo(5);
    }

    @Test
    @DisplayName("getTicketQuantity returns 0 when none and the stored value otherwise")
    void getTicketQuantity_basic() {
        assertThat(repo.getTicketQuantity(userId, eventId)).isZero();

        jdbc.update("INSERT INTO rsvp (UserID, EventID, Quantity) VALUES (?,?,?)",
                userId, eventId, 4);

        assertThat(repo.getTicketQuantity(userId, eventId)).isEqualTo(4);
    }

    @Test
    @DisplayName("delete removes existing RSVP and returns true; returns false when nothing to delete")
    void delete_basic() {
        // create one
        jdbc.update("INSERT INTO rsvp (UserID, EventID, Quantity) VALUES (?,?,?)",
                userId, eventId, 1);

        assertThat(repo.delete(userId, eventId)).isTrue();   // deleted
        assertThat(repo.delete(userId, eventId)).isFalse();  // already gone
    }

    @Test
    @DisplayName("exists is true only when a row exists for user + event")
    void exists_basic() {
        assertThat(repo.exists(userId, eventId)).isFalse();

        jdbc.update("INSERT INTO rsvp (UserID, EventID, Quantity) VALUES (?,?,?)",
                userId, eventId, 1);

        assertThat(repo.exists(userId, eventId)).isTrue();
    }

    @Test
    @DisplayName("countForEvent counts distinct RSVPs for that event")
    void countForEvent_basic() {
        // two different users RSVPed for the same event
        jdbc.update("INSERT INTO rsvp (UserID, EventID, Quantity) VALUES (?,?,?)",
                userId, eventId, 1);
        jdbc.update("INSERT INTO rsvp (UserID, EventID, Quantity) VALUES (?,?,?)",
                otherUserId, eventId, 2);

        assertThat(repo.countForEvent(eventId)).isEqualTo(2);
    }

    @Test
    @DisplayName("findEventIdsByUser returns all event IDs the user RSVPed for")
    void findEventIdsByUser_basic() {
        // same user RSVPs to two events
        jdbc.update("INSERT INTO rsvp (UserID, EventID, Quantity) VALUES (?,?,?)",
                userId, eventId, 1);
        jdbc.update("INSERT INTO rsvp (UserID, EventID, Quantity) VALUES (?,?,?)",
                userId, otherEventId, 1);

        List<Integer> ids = repo.findEventIdsByUser(userId);
        assertThat(ids).containsExactlyInAnyOrder(eventId, otherEventId);
    }
}
