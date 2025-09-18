// src/main/java/au/edu/rmit/sept/webapp/event/repositories/RsvpRepository.java
package au.edu.rmit.sept.webapp.event.repositories;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RsvpRepository {
    private final JdbcTemplate jdbc;

    public RsvpRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    /** Inserts (UserID, EventID) if not already present (unique_user_event). */
    public boolean insertIfAbsent(long userId, int eventId) {
        String sql = "INSERT IGNORE INTO `RSVP` (`UserID`,`EventID`) VALUES (?,?)";
        return jdbc.update(sql, userId, eventId) > 0;
    }
}
