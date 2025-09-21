
    package au.edu.rmit.sept.webapp.event.repositories;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class RsvpRepository {

    /** Get RSVP ID for a given user and event. */
    public Integer findRsvpIdByUserAndEvent(long userId, int eventId) {
        String sql = "SELECT RSVPId FROM `RSVP` WHERE `UserID` = ? AND `EventID` = ?";
        try {
            return jdbc.queryForObject(sql, Integer.class, userId, eventId);
        } catch (Exception e) {
            return null;
        }
    }
    private final JdbcTemplate jdbc;

    public RsvpRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Inserts (UserID, EventID) if not already present (unique_user_event). */
    public boolean insertIfAbsent(long userId, int eventId) {
        String sql = "INSERT IGNORE INTO `RSVP` (`UserID`,`EventID`) VALUES (?, ?)";
        return jdbc.update(sql, userId, eventId) > 0;
    }

    /** Removes an RSVP if it exists. Returns true if a row was deleted. */
    public boolean delete(long userId, int eventId) {
        String sql = "DELETE FROM `RSVP` WHERE `UserID` = ? AND `EventID` = ?";
        return jdbc.update(sql, userId, eventId) > 0;
    }

    /** Quick check if user already RSVP’d. */
    public boolean exists(long userId, int eventId) {
        String sql = "SELECT COUNT(*) FROM `RSVP` WHERE `UserID` = ? AND `EventID` = ?";
        Integer count = jdbc.queryForObject(sql, Integer.class, userId, eventId);
        return count != null && count > 0;
    }

    /** Count RSVPs for an event. */
    public int countForEvent(int eventId) {
        String sql = "SELECT COUNT(*) FROM `RSVP` WHERE `EventID` = ?";
        Integer count = jdbc.queryForObject(sql, Integer.class, eventId);
        return count != null ? count : 0;
    }

    public List<Integer> findEventIdsByUser(long userId) {
    String sql = "SELECT EventID FROM `RSVP` WHERE `UserID` = ?";
    return jdbc.queryForList(sql, Integer.class, userId);
}
}
