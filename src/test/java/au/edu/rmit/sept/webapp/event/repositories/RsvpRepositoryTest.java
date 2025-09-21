package au.edu.rmit.sept.webapp.event.repositories;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.profiles.active=test")
@Transactional
@Import(RsvpRepository.class)
class RsvpRepositoryTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private RsvpRepository repo;

    private long userId;
    private int eventId;

    @BeforeEach
    void setup() {
        // Insert a new user WITHOUT forcing UserID (let DB auto-generate)
        jdbc.update("INSERT INTO Users (Name, Email, Password) VALUES (?, ?, ?)",
                "Alice", "alice@example.com", "password123");

        userId = jdbc.queryForObject(
                "SELECT UserID FROM Users WHERE Email = ?",
                Long.class,
                "alice@example.com"
        );

        // Insert a new event (organiser is the user we just created)
        jdbc.update("""
            INSERT INTO Event (Organiser, Name, Description, Date, Location, Capacity, Price, Status, ImageURL)
            VALUES (?, ?, ?, CURRENT_DATE + 1, ?, ?, ?, 'active', ?)
        """, userId, "Test Event", "Description", "Campus", 100, 0, "https://example.com/image.jpg");

        eventId = jdbc.queryForObject(
                "SELECT EventID FROM Event WHERE Name = ?",
                Integer.class,
                "Test Event"
        );
    }

    @Test
    void insertIfAbsent_shouldInsertNewRsvp() {
        boolean inserted = repo.insertIfAbsent(userId, eventId);

        assertThat(inserted).isTrue();
        assertThat(repo.exists(userId, eventId)).isTrue();
    }

    @Test
    void delete_shouldRemoveExistingRsvp() {
        repo.insertIfAbsent(userId, eventId);

        boolean deleted = repo.delete(userId, eventId);

        assertThat(deleted).isTrue();
        assertThat(repo.exists(userId, eventId)).isFalse();
    }

    @Test
    void exists_shouldReturnTrueIfRsvpExists() {
        repo.insertIfAbsent(userId, eventId);

        assertThat(repo.exists(userId, eventId)).isTrue();
    }

    @Test
    void countForEvent_shouldReturnCorrectCount() {
        repo.insertIfAbsent(userId, eventId);

        int count = repo.countForEvent(eventId);

        assertThat(count).isEqualTo(1);
    }

    @Test
    void findEventIdsByUser_shouldReturnUserEvents() {
        repo.insertIfAbsent(userId, eventId);

        var eventIds = repo.findEventIdsByUser(userId);

        assertThat(eventIds).contains(eventId);
    }

    @Test
    void insertIfAbsent_shouldNotInsertDuplicate() {
        boolean firstInsert = repo.insertIfAbsent(userId, eventId);
        boolean secondInsert = repo.insertIfAbsent(userId, eventId);

        assertThat(firstInsert).isTrue();
        assertThat(secondInsert).isFalse();
    }

    @Test
    void delete_shouldReturnFalseWhenNothingDeleted() {
        boolean deleted = repo.delete(userId, eventId);
        assertThat(deleted).isFalse();
    }

    @Test
    void exists_shouldReturnFalseIfNoRsvp() {
        assertThat(repo.exists(userId, eventId)).isFalse();
    }

    @Test
    void countForEvent_shouldReturnZeroIfNoRsvps() {
        int count = repo.countForEvent(eventId);
        assertThat(count).isEqualTo(0);
    }

    @Test
    void findEventIdsByUser_shouldReturnEmptyListIfNoEvents() {
        var eventIds = repo.findEventIdsByUser(userId);
        assertThat(eventIds).isEmpty();
    }
}
