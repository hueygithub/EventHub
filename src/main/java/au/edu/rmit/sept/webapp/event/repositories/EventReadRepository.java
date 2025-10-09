package au.edu.rmit.sept.webapp.event.repositories;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public class EventReadRepository {
    private final JdbcTemplate jdbc;

    public EventReadRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record EventBasic(int eventId, String name, java.time.LocalDateTime date) {}

    public EventBasic getEventBasic(int eventId) {
        String sql = "SELECT EventID, Name, Date FROM event WHERE EventID = ? AND Status <> 'deleted'";
        return jdbc.queryForObject(sql, (rs, i) -> new EventBasic(
            rs.getInt("EventID"),
            rs.getString("Name"),
            rs.getTimestamp("Date").toLocalDateTime()
        ), eventId);
    }

    public List<EventBasic> listPastEventsForClub(int clubId) {
        String sql = """
            SELECT e.EventID, e.Name, e.Date
            FROM clubevent ce
            JOIN event e ON e.EventID = ce.EventID
            WHERE ce.ClubID = ?
              AND e.Status <> 'deleted'
              AND e.Date <= NOW()
            ORDER BY e.Date DESC
        """;
        return jdbc.query(sql,
            ps -> ps.setInt(1, clubId),
            (rs, i) -> new EventBasic(
                rs.getInt("EventID"),
                rs.getString("Name"),
                rs.getTimestamp("Date").toLocalDateTime()
            )
        );
    }

    public boolean isUserOrganizerForEvent(long userId, int eventId) {
        String sql = """
            SELECT EXISTS(
              SELECT 1
              FROM clubevent ce
              JOIN userclub uc ON uc.ClubID = ce.ClubID
              WHERE ce.EventID = ?
                AND uc.UserID = ?
                AND uc.Status = 'organiser'
            )
        """;
        Boolean b = jdbc.queryForObject(sql, Boolean.class, eventId, userId);
        return Boolean.TRUE.equals(b);
    }
}