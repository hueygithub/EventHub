package au.edu.rmit.sept.webapp.common.repositories;

import org.springframework.jdbc.core.JdbcTemplate;
// NOTE: This class is intentionally not annotated as a Spring bean to avoid
// clashing with au.edu.rmit.sept.webapp.user.repositories.NotificationRepository.
// If you need a common notification DAO in the future, either rename this class
// (e.g., CommonNotificationRepository) and inject it explicitly, or remove the
// user-scoped repository and adopt a single implementation.

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NotificationRepository {
    private final JdbcTemplate jdbc;

    public NotificationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Returns notifications for a user ordered by newest first.
     * Each map contains: notificationId (Integer), type (String), message (String).
     */
    public List<Map<String, Object>> findByUserId(long userId) {
        String sql = """
            SELECT NotificationID, Type, Message
            FROM notification
            WHERE UserID = ?
            ORDER BY NotificationID DESC
        """;
        return jdbc.query(sql, ps -> ps.setLong(1, userId), (rs, i) -> {
            Map<String, Object> m = new HashMap<>();
            m.put("notificationId", rs.getInt("NotificationID"));
            m.put("type", rs.getString("Type"));
            m.put("message", rs.getString("Message"));
            return m;
        });
    }
}
