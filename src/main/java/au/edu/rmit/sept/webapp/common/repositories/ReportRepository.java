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

    /* ---------------- Admin queries and actions for reports ---------------- */

    public int countPendingReportsForEvents() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM report WHERE Status='pending' AND EventID IS NOT NULL", Integer.class);
        return n == null ? 0 : n;
    }

    public int countPendingReportsForClubs() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM report WHERE Status='pending' AND ClubID IS NOT NULL", Integer.class);
        return n == null ? 0 : n;
    }

    public java.util.List<java.util.Map<String,Object>> listPendingEventReports() {
        String sql = """
            SELECT r.ReportID, r.EventID, e.Name AS EventName, r.UserID, r.Reason, r.Status
            FROM report r
            JOIN event e ON e.EventID = r.EventID
            WHERE r.Status = 'pending' AND r.EventID IS NOT NULL
            ORDER BY r.ReportID DESC
        """;
        return jdbc.query(sql, (rs, i) -> {
            java.util.Map<String,Object> m = new java.util.HashMap<>();
            m.put("reportId", rs.getInt("ReportID"));
            m.put("eventId", rs.getInt("EventID"));
            m.put("eventName", rs.getString("EventName"));
            m.put("userId", rs.getObject("UserID"));
            m.put("reason", rs.getString("Reason"));
            m.put("status", rs.getString("Status"));
            return m;
        });
    }

    public java.util.List<java.util.Map<String,Object>> listPendingClubReports() {
        String sql = """
            SELECT r.ReportID, r.ClubID, c.Name AS ClubName, r.UserID, r.Reason, r.Status
            FROM report r
            JOIN club c ON c.ClubID = r.ClubID
            WHERE r.Status = 'pending' AND r.ClubID IS NOT NULL
            ORDER BY r.ReportID DESC
        """;
        return jdbc.query(sql, (rs, i) -> {
            java.util.Map<String,Object> m = new java.util.HashMap<>();
            m.put("reportId", rs.getInt("ReportID"));
            m.put("clubId", rs.getInt("ClubID"));
            m.put("clubName", rs.getString("ClubName"));
            m.put("userId", rs.getObject("UserID"));
            m.put("reason", rs.getString("Reason"));
            m.put("status", rs.getString("Status"));
            return m;
        });
    }

    public int approveEventReport(int reportId, int eventId) {
        // Mark report approved and hide/cancel the event
    int a = jdbc.update("UPDATE report SET Status='approved' WHERE ReportID=?", reportId);
    int b = jdbc.update("UPDATE event SET Status='cancelled' WHERE EventID=? AND Status='active'", eventId);

        // Notify organiser that their event was cancelled by admin action
        try {
            java.util.Map<String,Object> row = jdbc.queryForMap(
                "SELECT Name AS name, Organiser AS organiser FROM event WHERE EventID = ?",
                eventId
            );
            String eventName = row != null ? (String) row.get("name") : null;
            Object orgObj = row != null ? row.get("organiser") : null;
            Long organiserId = null;
            if (orgObj instanceof Number) organiserId = ((Number) orgObj).longValue();

            if (organiserId != null) {
                String msg = eventName != null
                    ? "Your event '" + eventName + "' has been cancelled following admin review."
                    : "One of your events has been cancelled following admin review.";
                jdbc.update(
                    "INSERT INTO notification (Type, Message, UserID) VALUES (?, ?, ?)",
                    "event_deleted", msg, organiserId
                );
            }
        } catch (Exception ignore) {
            // Best-effort notification; do not fail moderation action on notify issues
        }

        return Math.max(a, b);
    }

    public int rejectEventReport(int reportId) {
        return jdbc.update("UPDATE report SET Status='rejected' WHERE ReportID=?", reportId);
    }

    public int approveClubReport(int reportId, int clubId) {
    int a = jdbc.update("UPDATE report SET Status='approved' WHERE ReportID=?", reportId);
    int b = jdbc.update("UPDATE club SET Status='deleted' WHERE ClubID=? AND Status <> 'deleted'", clubId);

        // Notify all organisers of the club that it has been deleted by admin action
        try {
            String clubName = null;
            try {
                clubName = jdbc.queryForObject(
                    "SELECT Name FROM club WHERE ClubID = ?",
                    String.class,
                    clubId
                );
            } catch (Exception ignoredName) { /* optional */ }

            java.util.List<Long> organiserIds = jdbc.query(
                "SELECT UserID FROM userclub WHERE ClubID = ? AND Status = 'organiser'",
                ps -> ps.setInt(1, clubId),
                (rs, i) -> {
                    java.lang.Long uid = null;
                    java.lang.Object o = rs.getObject("UserID");
                    if (o instanceof java.lang.Number) uid = ((java.lang.Number) o).longValue();
                    return uid;
                }
            );

            if (organiserIds != null) {
                String msg = clubName != null
                    ? "Your club '" + clubName + "' has been removed following admin review."
                    : "One of your clubs has been removed following admin review.";
                for (Long uid : organiserIds) {
                    if (uid != null) {
                        jdbc.update(
                            "INSERT INTO notification (Type, Message, UserID) VALUES (?, ?, ?)",
                            "club_deleted", msg, uid
                        );
                    }
                }
            }
        } catch (Exception ignore) {
            // Best-effort notification; do not fail moderation action on notify issues
        }

        return Math.max(a, b);
    }

    public int rejectClubReport(int reportId) {
        return jdbc.update("UPDATE report SET Status='rejected' WHERE ReportID=?", reportId);
    }
}
