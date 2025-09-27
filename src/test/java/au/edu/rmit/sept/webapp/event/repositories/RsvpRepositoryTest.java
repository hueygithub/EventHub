package au.edu.rmit.sept.webapp.event.repositories;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

<<<<<<< HEAD
import java.util.List;

=======
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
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
<<<<<<< HEAD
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
=======
    jdbc.update("INSERT INTO users (Name, Email, Password) VALUES (?, ?, ?)",
        "Alice", "alice@example.com", "password123");

    userId = jdbc.queryForObject(
        "SELECT UserID FROM users WHERE Email = ?",
        Long.class,
        "alice@example.com"
    );

    // Insert a new event (organiser is the user we just created)
    jdbc.update("""
        INSERT INTO event (Organiser, Name, Description, Date, Location, Capacity, Price, Status, ImageURL)
        VALUES (?, ?, ?, CURRENT_DATE + 1, ?, ?, ?, 'active', ?)
    """, userId, "Test Event", "Description", "Campus", 100, 0, "https://example.com/image.jpg");

    eventId = jdbc.queryForObject(
        "SELECT EventID FROM event WHERE Name = ?",
        Integer.class,
        "Test Event"
    );
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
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
