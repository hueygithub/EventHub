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

        // Gather RSVP userIds BEFORE deleting RSVPs so we can notify them
        java.util.List<Long> rsvpUserIds = java.util.Collections.emptyList();
        try {
            rsvpUserIds = jdbc.query(
                "SELECT UserID FROM rsvp WHERE EventID = ?",
                ps -> ps.setInt(1, eventId),
                (rs, i) -> {
                    java.lang.Object o = rs.getObject("UserID");
                    return (o instanceof java.lang.Number) ? ((java.lang.Number) o).longValue() : null;
                }
            );
        } catch (Exception ignored) { /* optional */ }

        // Un-RSVP all users from this event (cleanup any existing RSVPs)
        try {
            jdbc.update("DELETE FROM rsvp WHERE EventID = ?", eventId);
        } catch (Exception ignoredRsvp) {
            // best-effort cleanup; do not fail moderation if this fails
        }

        // Notify organiser and any RSVP'd users that the event was cancelled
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

            // Notify all users who had RSVPs that their RSVP was removed due to cancellation
            if (rsvpUserIds != null && !rsvpUserIds.isEmpty()) {
                String attendeeMsg = eventName != null
                    ? "The event '" + eventName + "' was cancelled by admin and your RSVP has been removed."
                    : "An event you RSVPed to was cancelled by admin and your RSVP has been removed.";
                for (Long uid : rsvpUserIds) {
                    if (uid != null) {
                        jdbc.update(
                            "INSERT INTO notification (Type, Message, UserID) VALUES (?, ?, ?)",
                            "event_deleted", attendeeMsg, uid
                        );
                    }
                }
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

            // Notify non-organiser members they were removed because the club was deleted
            try {
                java.util.List<Long> memberIds = jdbc.query(
                    "SELECT UserID FROM userclub WHERE ClubID = ? AND (Status <> 'organiser' OR Status IS NULL)",
                    ps -> ps.setInt(1, clubId),
                    (rs, i) -> {
                        java.lang.Object o = rs.getObject("UserID");
                        return (o instanceof java.lang.Number) ? ((java.lang.Number) o).longValue() : null;
                    }
                );
                if (memberIds != null && !memberIds.isEmpty()) {
                    String memberMsg = clubName != null
                        ? "The club '" + clubName + "' was deleted by admin and you were removed from the club."
                        : "A club you were a member of was deleted by admin and you were removed.";
                    for (Long uid : memberIds) {
                        if (uid != null) {
                            jdbc.update(
                                "INSERT INTO notification (Type, Message, UserID) VALUES (?, ?, ?)",
                                "club_deleted", memberMsg, uid
                            );
                        }
                    }
                }
            } catch (Exception ignoredMembers) { /* optional */ }

            // Remove all memberships for this club so users are no longer in it
            try {
                jdbc.update("DELETE FROM userclub WHERE ClubID = ?", clubId);
            } catch (Exception ignoredMemberships) {
                // best-effort; do not fail moderation if cleanup fails
            }

            // Remove organiser badge for this club from users (badge created as "Organiser of <ClubName>")
            if (clubName != null && !clubName.isBlank()) {
                try {
                    Long badgeId = null;
                    try {
                        badgeId = jdbc.queryForObject(
                            "SELECT BadgeID FROM badge WHERE Name = ?",
                            Long.class,
                            "Organiser of " + clubName
                        );
                    } catch (Exception ignoredFindBadge) {
                        // badge not found—nothing to remove
                    }
                    if (badgeId != null) {
                        jdbc.update("DELETE FROM userbadge WHERE BadgeID = ?", badgeId);
                        // Optionally remove the badge itself if no one has it anymore
                        try {
                            Integer cnt = jdbc.queryForObject(
                                "SELECT COUNT(*) FROM userbadge WHERE BadgeID = ?",
                                Integer.class,
                                badgeId
                            );
                            if (cnt != null && cnt == 0) {
                                jdbc.update("DELETE FROM badge WHERE BadgeID = ?", badgeId);
                            }
                        } catch (Exception ignoredCleanup) { /* optional */ }
                    }
                } catch (Exception ignoredBadges) {
                    // best-effort; do not fail moderation if cleanup fails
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
