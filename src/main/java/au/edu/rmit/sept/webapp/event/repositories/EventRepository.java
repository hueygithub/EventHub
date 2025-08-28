package au.edu.rmit.sept.webapp.event.repositories;

import au.edu.rmit.sept.webapp.event.models.Event;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class EventRepository {

    private final JdbcTemplate jdbcTemplate;
    private final EventRowMapper rowMapper = new EventRowMapper();

    public EventRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Show “visible” events (exclude deleted). Adjust if you want truly all.
    public List<Event> findAllVisible() {
        String sql = """
            SELECT `EventID`,`Organiser`,`Name`,`Description`,`Date`,
                   `Location`,`Capacity`,`Price`,`Status`
            FROM `Event`
            WHERE `Status` <> 'deleted'
            ORDER BY `Date` DESC
            """;
        return jdbcTemplate.query(sql, rowMapper);
    }

    // If you really want every row including deleted, use this.
    public List<Event> findAllIncludingDeleted() {
        String sql = """
            SELECT `EventID`,`Organiser`,`Name`,`Description`,`Date`,
                   `Location`,`Capacity`,`Price`,`Status`
            FROM `Event`
            ORDER BY `Date` DESC
            """;
        return jdbcTemplate.query(sql, rowMapper);
    }
}
