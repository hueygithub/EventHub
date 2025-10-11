package au.edu.rmit.sept.webapp.common.services;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@ActiveProfiles("test")
@Import(CommentUserReportService.class)
class ReportUserFunctionalityTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private CommentUserReportService service;

    private long insertUser(String email) {
        jdbc.update("INSERT INTO users (Name, Email, Password) VALUES (?,?,?)", "Target User", email, "pw");
        return jdbc.queryForObject("SELECT UserID FROM users WHERE Email=?", Long.class, email);
    }

    @Test
    void reportUser_insertsPendingRowWithUserIdOnly() {
        long targetUserId = insertUser("target1@example.com");

        service.reportUser(targetUserId, 999L, "Abusive behaviour");

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT ReportID, UserID, CommentID, EventID, Status FROM report WHERE UserID = ? ORDER BY ReportID DESC LIMIT 1",
                targetUserId
        );
        assertThat(((Number) row.get("USERID")).longValue()).isEqualTo(targetUserId);
        assertThat(row.get("COMMENTID")).isNull();
        assertThat(row.get("EVENTID")).isNull();
        assertThat(row.get("STATUS")).isEqualTo("pending");
    }

    @Test
    void approveUserReport_deletesUser_andRelatedData() {
        long targetUserId = insertUser("target2@example.com");
        jdbc.update("INSERT INTO feedback (EventID, UserID, Rating, Comment) VALUES (?,?,?,?)", 1, targetUserId, 3, "test");

        service.reportUser(targetUserId, 1L, "Spam");
        int reportId = jdbc.queryForObject(
                "SELECT ReportID FROM report WHERE UserID = ? ORDER BY ReportID DESC LIMIT 1",
                Integer.class, targetUserId
        );

        service.approveUserReport(reportId, targetUserId);

        Integer userCount = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE UserID = ?", Integer.class, targetUserId);
        Integer feedbackCount = jdbc.queryForObject("SELECT COUNT(*) FROM feedback WHERE UserID = ?", Integer.class, targetUserId);
        Integer remainingReports = jdbc.queryForObject("SELECT COUNT(*) FROM report WHERE UserID = ?", Integer.class, targetUserId);

        assertThat(userCount).isZero();
        assertThat(feedbackCount).isZero();
        assertThat(remainingReports).isZero();
    }
}