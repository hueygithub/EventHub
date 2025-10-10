package au.edu.rmit.sept.webapp.event.repositories;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class FeedbackRepository {
    private final JdbcTemplate jdbc;
    public FeedbackRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record CommentView(Long userId, String author, String avatarUrl, Integer rating, String comment) {}

    public List<CommentView> listByEvent(int eventId) {
        // Try to fetch username and avatar if available. If schema differs, fall back gracefully.
        try {
            String sql = """
                SELECT f.UserID,
                       f.Rating,
                       f.Comment,
                       u.Username AS Author,
                       u.AvatarUrl AS AvatarUrl
                FROM feedback f
                LEFT JOIN users u ON u.UserID = f.UserID
                WHERE f.EventID = ?
                ORDER BY f.FeedbackID DESC
            """;
            return jdbc.query(sql, ps -> ps.setInt(1, eventId), (rs, i) -> new CommentView(
                rs.getObject("UserID") == null ? null : rs.getLong("UserID"),
                rs.getString("Author"),
                rs.getString("AvatarUrl"),
                rs.getInt("Rating"),
                rs.getString("Comment")
            ));
        } catch (DataAccessException e) {
            // Fallback: no join, no username/avatar columns
            String sql = "SELECT UserID, Rating, Comment FROM feedback WHERE EventID = ? ORDER BY FeedbackID DESC";
            return jdbc.query(sql, ps -> ps.setInt(1, eventId), (rs, i) -> new CommentView(
                rs.getObject("UserID") == null ? null : rs.getLong("UserID"),
                null,
                null,
                rs.getInt("Rating"),
                rs.getString("Comment")
            ));
        }
    }

    public void addFeedback(int eventId, long userId, int rating, String comment) {
        jdbc.update("INSERT INTO feedback (EventID, UserID, Rating, Comment) VALUES (?, ?, ?, ?)",
                eventId, userId, rating, comment);
    }
}