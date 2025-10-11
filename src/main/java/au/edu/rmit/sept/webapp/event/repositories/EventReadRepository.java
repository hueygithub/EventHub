package au.edu.rmit.sept.webapp.event.repositories;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class EventReadRepository {
    private final JdbcTemplate jdbc;
    public EventReadRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record EventBasic(int eventId, String name, LocalDateTime date) {}

    public EventBasic getEventBasic(int eventId) {
        // Use backticks in case columns are named `Name` and `Date`
        String sql = "SELECT `EventID`, `Name`, `Date` FROM event WHERE EventID = ? AND Status <> 'deleted'";
        return jdbc.queryForObject(sql, (rs, i) -> {
            Timestamp ts = rs.getTimestamp("Date");
            LocalDateTime dt = ts != null ? ts.toLocalDateTime() : null;
            return new EventBasic(
                rs.getInt("EventID"),
                rs.getString("Name"),
                dt
            );
        }, eventId);
    }

    public List<EventBasic> listPastEventsForClub(int clubId) {
        String sql = """
            SELECT e.`EventID`, e.`Name`, e.`Date`
            FROM clubevent ce
            JOIN event e ON e.EventID = ce.EventID
            WHERE ce.ClubID = ?
              AND e.Status <> 'deleted'
              AND e.`Date` <= NOW()
            ORDER BY e.`Date` DESC
        """;
        return jdbc.query(sql, ps -> ps.setInt(1, clubId), (rs, i) -> {
            Timestamp ts = rs.getTimestamp("Date");
            LocalDateTime dt = ts != null ? ts.toLocalDateTime() : null;
            return new EventBasic(
                rs.getInt("EventID"),
                rs.getString("Name"),
                dt
            );
        });
    }

    public boolean isUserOrganizerForEvent(long userId, int eventId) {
        String sql = """
            SELECT EXISTS(
              SELECT 1
              FROM clubevent ce
              JOIN userclub uc ON uc.ClubID = ce.ClubID
              WHERE ce.EventID = ?
                AND uc.UserID = ?
                AND LOWER(uc.Status) IN ('organiser','organizer')
            )
        """;
        Boolean b = jdbc.queryForObject(sql, Boolean.class, eventId, userId);
        return Boolean.TRUE.equals(b);
    }
}