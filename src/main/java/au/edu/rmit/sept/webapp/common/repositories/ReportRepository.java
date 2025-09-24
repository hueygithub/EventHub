package au.edu.rmit.sept.webapp.common.repositories;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

    /**
     * Repository for handling event and club report operations in the database.
     */
@Repository
public class ReportRepository {
    private final JdbcTemplate jdbc;

    /**
     * Constructor for ReportRepository.
     * @param jdbc JdbcTemplate for database access
     */
    public ReportRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void reportEvent(int eventId, Long userId, String reason) {
    /**
     * Report an event by inserting a record into the Report table.
     * @param eventId Event ID
     * @param userId User ID (nullable)
     * @param reason Reason for report
     */
        jdbc.update(
            "INSERT INTO report (EventID, UserID, Reason, Status) VALUES (?, ?, ?, 'pending')",
            eventId, userId != null ? userId.intValue() : null, reason
        );
    }

    /**
     * Report a club by inserting a record into the Report table.
     * @param clubId Club ID
     * @param userId User ID (nullable)
     * @param reason Reason for report
     */
    // Add this method for club reports
    public void reportClub(int clubId, Long userId, String reason) {
        jdbc.update(
            "INSERT INTO report (ClubID, UserID, Reason, Status) VALUES (?, ?, ?, 'pending')",
            clubId, userId != null ? userId.intValue() : null, reason
        );
    }
}
