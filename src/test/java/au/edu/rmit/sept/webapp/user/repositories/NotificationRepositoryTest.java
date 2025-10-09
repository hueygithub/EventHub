package au.edu.rmit.sept.webapp.user.repositories;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

@JdbcTest
@Import(NotificationRepository.class)
@ActiveProfiles("test")
class NotificationRepositoryTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private NotificationRepository repo;

    private long userId;

    @BeforeEach
    void setup() {
        jdbc.update("INSERT INTO users (Name, Email, Password) VALUES (?,?,?)", "Test User", "test@example.com", "pw");
        userId = jdbc.queryForObject("SELECT UserID FROM users WHERE Email=?", Long.class, "test@example.com");
    }

    @Test
    void acknowledge_updatesStatusAndCount() {
        // create two visible notifications
        repo.create("INFO", "Hello", userId);
        repo.create("INFO", "World", userId);
        assertThat(repo.countByUser(userId)).isEqualTo(2);

        // pick one to acknowledge
        List<Map<String,Object>> list = repo.listByUser(userId);
        int firstId = (int) list.get(0).get("notificationId");
        int updated = repo.acknowledge(userId, firstId);
        assertThat(updated).isEqualTo(1);

        // count should now be 1
        assertThat(repo.countByUser(userId)).isEqualTo(1);

        // ensure acknowledged no longer appears in list
        List<Map<String,Object>> after = repo.listByUser(userId);
        assertThat(after).extracting(m -> m.get("notificationId")).doesNotContain(firstId);
    }
}
