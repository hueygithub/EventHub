package au.edu.rmit.sept.webapp.common.services;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CommentUserReportService {
    private final JdbcTemplate jdbc;

    public CommentUserReportService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Helper: insert notification using either common schema
    private void notifyUser(long userId, String message) {
        // Try: singular table with Type column
        try {
            jdbc.update(
                "INSERT INTO notification (Type, Message, UserID, CreatedAt) VALUES (?, ?, ?, NOW())",
                "moderation", message, userId
            );
            return;
        } catch (DataAccessException ignore) {}

        // Fallback: plural table with IsRead
        try {
            jdbc.update(
                "INSERT INTO notifications (UserID, Message, CreatedAt, IsRead) VALUES (?, ?, NOW(), 0)",
                userId, message
            );
        } catch (DataAccessException ignore) {
            // Last resort: ignore to not break moderation flow
        }
    }

    public void reportComment(int eventId, int commentId, Long reporterUserId, String reason) {
        String sql = """
            INSERT INTO report (UserID, AdminID, EventID, ClubID, CommentID, ImageID, Reason, Status)
            VALUES (NULL, NULL, NULL, NULL, ?, NULL, ?, 'pending')
        """;
        jdbc.update(sql, commentId, reason);
    }

    public void reportUser(long targetUserId, Long reporterUserId, String reason) {
        String sql = "INSERT INTO report (UserID, AdminID, EventID, ClubID, CommentID, ImageID, Reason, Status) VALUES (?, NULL, NULL, NULL, NULL, NULL, ?, 'pending')";
        jdbc.update(sql, targetUserId, reason);
    }

    public record CommentReportRow(int reportId, int commentId, String commentText, String reason) {}
    public record UserReportRow(int reportId, long userId, String userName, String reason) {}

    public List<CommentReportRow> listPendingCommentReports() {
        String sql = """
            SELECT r.ReportID, r.CommentID, f.Comment AS CommentText, r.Reason
            FROM report r
            JOIN feedback f ON f.FeedbackID = r.CommentID
            WHERE r.Status = 'pending' AND r.CommentID IS NOT NULL
            ORDER BY r.ReportID DESC
        """;
        return jdbc.query(sql, (rs, i) -> new CommentReportRow(
                rs.getInt("ReportID"),
                rs.getInt("CommentID"),
                rs.getString("CommentText"),
                rs.getString("Reason")
        ));
    }

    public List<UserReportRow> listPendingUserReports() {
        String sql = """
            SELECT r.ReportID, r.UserID, u.Name AS UserName, r.Reason
            FROM report r
            JOIN users u ON u.UserID = r.UserID
            WHERE r.Status = 'pending' AND r.UserID IS NOT NULL AND r.CommentID IS NULL
            ORDER BY r.ReportID DESC
        """;
        return jdbc.query(sql, (rs, i) -> new UserReportRow(
                rs.getInt("ReportID"),
                rs.getLong("UserID"),
                rs.getString("UserName"),
                rs.getString("Reason")
        ));
    }

    public int countPendingCommentReports() {
        Integer c = jdbc.queryForObject("SELECT COUNT(*) FROM report WHERE Status = 'pending' AND CommentID IS NOT NULL", Integer.class);
        return c == null ? 0 : c;
    }

    public int countPendingUserReports() {
        Integer c = jdbc.queryForObject("SELECT COUNT(*) FROM report WHERE Status = 'pending' AND UserID IS NOT NULL AND CommentID IS NULL", Integer.class);
        return c == null ? 0 : c;
    }

    @Transactional
    public void approveCommentReport(int reportId, int commentId) {
        Long authorId = null;
        try {
            authorId = jdbc.queryForObject(
                "SELECT UserID FROM feedback WHERE FeedbackID = ?",
                Long.class, commentId
            );
        } catch (DataAccessException ignore) {}

        jdbc.update("DELETE FROM feedback WHERE FeedbackID = ?", commentId);
        jdbc.update("UPDATE report SET Status = 'approved' WHERE ReportID = ?", reportId);

        if (authorId != null) {
            notifyUser(authorId, "Your comment was removed by an administrator due to reports.");
        }
    }

    public void rejectCommentReport(int reportId) {
        jdbc.update("UPDATE report SET Status = 'rejected' WHERE ReportID = ?", reportId);
    }

    @Transactional
    public void approveUserReport(int reportId, long userId) {
        jdbc.update("UPDATE report SET Status = 'approved' WHERE ReportID = ?", reportId);
        String email = null;
        try { email = jdbc.queryForObject("SELECT Email FROM users WHERE UserID = ?", String.class, userId); } catch (DataAccessException ignore) {}
        try { jdbc.update("DELETE FROM report WHERE CommentID IN (SELECT FeedbackID FROM feedback WHERE UserID = ?)", userId); } catch (DataAccessException ignore) {}
        try { jdbc.update("DELETE FROM feedback WHERE UserID = ?", userId); } catch (DataAccessException ignore) {}
        try { jdbc.update("DELETE FROM report WHERE UserID = ?", userId); } catch (DataAccessException ignore) {}
        try { jdbc.update("UPDATE users SET IsActive = 0 WHERE UserID = ?", userId); } catch (DataAccessException ignore) {}
        try { jdbc.update("UPDATE users SET Status = 'banned' WHERE UserID = ?", userId); } catch (DataAccessException ignore) {}
        try { jdbc.update("UPDATE users SET Password = CONCAT(UUID(), ':', UUID()) WHERE UserID = ?", userId); } catch (DataAccessException ignore) {}
        if (email != null) {
            try { jdbc.update("DELETE FROM spring_session WHERE PRINCIPAL_NAME = ?", email); } catch (DataAccessException ignore) {}
        }
        try { jdbc.update("DELETE FROM users WHERE UserID = ?", userId); } catch (DataAccessException ignore) {}
    }

    public void rejectUserReport(int reportId) {
        jdbc.update("UPDATE report SET Status = 'rejected' WHERE ReportID = ?", reportId);
    }
}