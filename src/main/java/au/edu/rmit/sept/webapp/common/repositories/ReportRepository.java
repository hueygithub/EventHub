package au.edu.rmit.sept.webapp.common.repositories;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ReportRepository {
    private final JdbcTemplate jdbc;

    public ReportRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void reportEvent(int eventId, Long userId, String reason) {
        jdbc.update(
            "INSERT INTO Report (EventID, UserID, Reason, Status) VALUES (?, ?, ?, 'pending')",
            eventId, userId != null ? userId.intValue() : null, reason
        );
    }

    // Add this method for club reports
    public void reportClub(int clubId, Long userId, String reason) {
        jdbc.update(
            "INSERT INTO Report (ClubID, UserID, Reason, Status) VALUES (?, ?, ?, 'pending')",
            clubId, userId != null ? userId.intValue() : null, reason
        );
    }
}
