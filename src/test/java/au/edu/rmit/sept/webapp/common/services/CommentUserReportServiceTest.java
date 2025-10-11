package au.edu.rmit.sept.webapp.common.services;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@ActiveProfiles("test")
@Import(CommentUserReportService.class)
class CommentUserReportServiceTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private CommentUserReportService service;

    private int insertFeedback(int eventId, long userId, String text) {
        jdbc.update("INSERT INTO feedback (EventID, UserID, Rating, Comment) VALUES (?,?,?,?)",
                eventId, userId, 5, text);
        return jdbc.queryForObject("SELECT FeedbackID FROM feedback WHERE Comment = ?", Integer.class, text);
    }

    @Test
    void reportComment_insertsPendingRowWithCommentIdOnly() {
        int eventId = 1;
        long userId = 2L;
        String body = "Test comment " + UUID.randomUUID();
        int commentId = insertFeedback(eventId, userId, body);

        service.reportComment(eventId, commentId, 1L, "Reason text");

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT ReportID, EventID, CommentID, Status FROM report WHERE CommentID = ? ORDER BY ReportID DESC LIMIT 1",
                commentId
        );
        assertThat(((Number) row.get("COMMENTID")).intValue()).isEqualTo(commentId);
        assertThat(row.get("EVENTID")).isNull();
        assertThat(row.get("STATUS")).isEqualTo("pending");
    }

    @Test
    void approveCommentReport_deletesFeedback_andRemovesOrApprovesReport() {
        int eventId = 1;
        long userId = 2L;
        String body = "To be removed " + UUID.randomUUID();
        int commentId = insertFeedback(eventId, userId, body);

        service.reportComment(eventId, commentId, 9L, "Abusive");
        int reportId = jdbc.queryForObject(
                "SELECT ReportID FROM report WHERE CommentID = ? ORDER BY ReportID DESC LIMIT 1",
                Integer.class, commentId
        );

        service.approveCommentReport(reportId, commentId);

        Integer feedbackCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM feedback WHERE FeedbackID = ?",
                Integer.class, commentId
        );
        assertThat(feedbackCount).isZero();

        Integer reportCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM report WHERE ReportID = ?",
                Integer.class, reportId
        );
        if (reportCount != null && reportCount > 0) {
            String status = jdbc.queryForObject(
                    "SELECT Status FROM report WHERE ReportID = ?",
                    String.class, reportId
            );
            assertThat(status).isEqualTo("approved");
        }
    }
}