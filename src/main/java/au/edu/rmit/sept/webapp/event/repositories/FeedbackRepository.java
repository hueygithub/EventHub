package au.edu.rmit.sept.webapp.event.repositories;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class FeedbackRepository {
    private static final String DEFAULT_AVATAR = "/images/default-avatar.png";

    private final JdbcTemplate jdbc;
    public FeedbackRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record CommentView(Long feedbackId, Long userId, String author, String avatarUrl, Integer rating, String comment) {}

    public List<CommentView> listByEvent(int eventId) {
        // Primary: profiles table per your schema
        String sqlProfiles = """
            SELECT f.FeedbackID, f.UserID, f.Rating, f.Comment, p.display_name AS Author, p.avatar_url AS AvatarUrl
            FROM feedback f
            LEFT JOIN profiles p ON p.user_id = f.UserID
            WHERE f.EventID = ?
            ORDER BY f.FeedbackID DESC
        """;
        try {
            return jdbc.query(sqlProfiles, ps -> ps.setInt(1, eventId), (rs, i) -> {
                Long fid = rs.getLong("FeedbackID");
                Long uid = rs.getObject("UserID") == null ? null : rs.getLong("UserID");
                String author = rs.getString("Author");
                String avatar = rs.getString("AvatarUrl");
                if (author == null || author.isBlank()) author = uid != null ? "User #" + uid : "User";
                if (avatar == null || avatar.isBlank()) avatar = DEFAULT_AVATAR;
                int rating = Math.max(1, Math.min(5, rs.getInt("Rating")));
                return new CommentView(fid, uid, author, avatar, rating, rs.getString("Comment"));
            });
        } catch (DataAccessException ignore) {
            // Fallback: use users table (Name, ImageURL) if profiles doesn’t exist
        }

        String sqlUsers = """
            SELECT f.FeedbackID, f.UserID, f.Rating, f.Comment, u.Name AS Author, u.ImageURL AS AvatarUrl
            FROM feedback f
            LEFT JOIN users u ON u.UserID = f.UserID
            WHERE f.EventID = ?
            ORDER BY f.FeedbackID DESC
        """;
        try {
            return jdbc.query(sqlUsers, ps -> ps.setInt(1, eventId), (rs, i) -> {
                Long fid = rs.getLong("FeedbackID");
                Long uid = rs.getObject("UserID") == null ? null : rs.getLong("UserID");
                String author = rs.getString("Author");
                String avatar = rs.getString("AvatarUrl");
                if (author == null || author.isBlank()) author = uid != null ? "User #" + uid : "User";
                if (avatar == null || avatar.isBlank()) avatar = DEFAULT_AVATAR;
                int rating = Math.max(1, Math.min(5, rs.getInt("Rating")));
                return new CommentView(fid, uid, author, avatar, rating, rs.getString("Comment"));
            });
        } catch (DataAccessException ignore2) {
            // Final fallback: no join
        }

        String fallback = "SELECT FeedbackID, UserID, Rating, Comment FROM feedback WHERE EventID = ? ORDER BY FeedbackID DESC";
        return jdbc.query(fallback, ps -> ps.setInt(1, eventId), (rs, i) -> {
            Long fid = rs.getLong("FeedbackID");
            Long uid = rs.getObject("UserID") == null ? null : rs.getLong("UserID");
            String author = uid != null ? "User #" + uid : "User";
            int rating = Math.max(1, Math.min(5, rs.getInt("Rating")));
            return new CommentView(fid, uid, author, DEFAULT_AVATAR, rating, rs.getString("Comment"));
        });
    }

    public void addFeedback(int eventId, long userId, int rating, String comment) {
        int r = Math.max(1, Math.min(5, rating));
        jdbc.update("INSERT INTO feedback (EventID, UserID, Rating, Comment) VALUES (?, ?, ?, ?)",
                eventId, userId, r, comment);
    }
}