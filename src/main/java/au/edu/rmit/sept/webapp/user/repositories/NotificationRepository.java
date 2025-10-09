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
            SELECT NotificationID, Type, Message, Status
            FROM notification
            WHERE UserID = ? AND Status = 'visible'
            ORDER BY NotificationID DESC
            """;
        return jdbc.query(sql, ps -> ps.setLong(1, userId), (rs, i) -> {
            Map<String, Object> m = new HashMap<>();
            m.put("notificationId", rs.getInt("NotificationID"));
            m.put("type", rs.getString("Type"));
            m.put("message", rs.getString("Message"));
            m.put("status", rs.getString("Status"));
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
     * Creates a notification for a user with a default type.
     * @param userId User ID
     * @param message Notification message
     */
    public void createNotification(long userId, String message) {
        create("info", message, userId);
    }

    /**
     * Returns count of notifications for a user.
     */
    public int countByUser(long userId) {
        Integer n = jdbc.queryForObject(
            "SELECT COUNT(*) FROM notification WHERE UserID = ? AND Status = 'visible'",
            Integer.class,
            userId
        );
        return n == null ? 0 : n;
    }

    /**
     * Deletes a single notification for the specified user.
     * Returns the number of rows affected (0 if none).
     */
    public int acknowledge(long userId, int notificationId) {
    int rows = jdbc.update(
            "UPDATE notification SET Status='acknowledged' WHERE NotificationID = ? AND UserID = ? AND Status = 'visible'",
            notificationId, userId
        );
        return rows;
    }

    /**
     * Permanently deletes a single notification for the specified user.
     * Returns the number of rows affected (0 if none).
     */
    public int delete(long userId, int notificationId) {
        return jdbc.update(
                "DELETE FROM notification WHERE NotificationID = ? AND UserID = ?",
                notificationId, userId
        );
    }
}
