package au.edu.rmit.sept.webapp.common.services;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CommentUserReportService {
    private final JdbcTemplate jdbc;

    public CommentUserReportService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void reportComment(int eventId, int commentId, Long reporterUserId, String reason) {
        String sql = "INSERT INTO report (UserID, AdminID, EventID, ClubID, CommentID, ImageID, Reason, Status) VALUES (?, NULL, ?, NULL, ?, NULL, ?, 'pending')";
        jdbc.update(sql, null, eventId, commentId, reason);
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

    public void approveCommentReport(int reportId, int commentId) {
        jdbc.update("DELETE FROM feedback WHERE FeedbackID = ?", commentId);
        jdbc.update("UPDATE report SET Status = 'approved' WHERE ReportID = ?", reportId);
    }

    public void rejectCommentReport(int reportId) {
        jdbc.update("UPDATE report SET Status = 'rejected' WHERE ReportID = ?", reportId);
    }

    public void approveUserReport(int reportId, long userId) {
        jdbc.update("UPDATE report SET Status = 'approved' WHERE ReportID = ?", reportId);
    }

    public void rejectUserReport(int reportId) {
        jdbc.update("UPDATE report SET Status = 'rejected' WHERE ReportID = ?", reportId);
    }
}