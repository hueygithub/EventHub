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

    // Only show visible events
    public List<Event> findAllVisible() {
        String sql = """
            SELECT `EventID`,`Organiser`,`Name`,`Description`,`Date`,
                   `Location`,`Capacity`,`Price`,`Status`, 'ImageUrl'
            FROM `Event`
            WHERE `Status` <> 'deleted' AND `Date` >= NOW()
            ORDER BY `Date` ASC
            """;
        return jdbcTemplate.query(sql, rowMapper);
    }
}
