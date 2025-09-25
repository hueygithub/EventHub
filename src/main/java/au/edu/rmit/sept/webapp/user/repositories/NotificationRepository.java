package au.edu.rmit.sept.webapp.user.repositories;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class NotificationRepository {
    private final JdbcTemplate jdbc;

    public NotificationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Returns notifications for a user ordered by newest first.
     * Keys: notificationId (Integer), type (String), message (String).
     */
    public List<Map<String, Object>> listByUser(long userId) {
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

    /**
     * Creates a notification for a user.
     */
    public void create(String type, String message, long userId) {
        jdbc.update("INSERT INTO notification (Type, Message, UserID) VALUES (?, ?, ?)", type, message, userId);
    }

    /**
     * Returns count of notifications for a user.
     */
    public int countByUser(long userId) {
        Integer n = jdbc.queryForObject(
            "SELECT COUNT(*) FROM notification WHERE UserID = ?",
            Integer.class,
            userId
        );
        return n == null ? 0 : n;
    }
}
