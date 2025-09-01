package au.edu.rmit.sept.webapp.event.repositories;

import au.edu.rmit.sept.webapp.event.models.ClubSummary;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class EventRepository {

    private final JdbcTemplate jdbc;
    private final EventRowMapper rowMapper = new EventRowMapper();

    public EventRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Only show visible events
    public List<EventModel> findAllVisible() {
        String sql = """
            SELECT `EventID`,`Organiser`,`Name`,`Description`,`Date`,
                   `Location`,`Capacity`,`Price`,`Status`, 'ImageUrl'
            FROM `Event`
            WHERE `Status` <> 'deleted' AND `Date` >= NOW()
            ORDER BY `Date` ASC
            """;
        return jdbc.query(sql, rowMapper);
    }

        public Optional<EventModel> findById(int id) {
        String sql = """
            SELECT `EventID`,`Organiser`,`Name`,`Description`,`Date`,
                   `Location`,`Capacity`,`Price`,`Status`,`ImageUrl`
            FROM `Event` WHERE `EventID`=?
            """;
        return jdbc.query(sql, rowMapper, id).stream().findFirst();
    }


    public List<String> findTagsByEventId(int eventId) {
        String sql = """
            SELECT t.`Name`
            FROM `Tag` t
            JOIN `EventTag` et ON et.`TagID` = t.`TagID`
            WHERE et.`EventID` = ?
            ORDER BY t.`Name`
            """;
        return jdbc.query(sql, (rs, i) -> rs.getString(1), eventId);
    }

    // optional/for later wiring
    public Optional<ClubSummary> findPrimaryClubByEventId(int eventId) {
        String sql = """
            SELECT c.`ClubID`, c.`Name`, COALESCE(c.`Description`, '') AS `Description`
            FROM `Club` c
            JOIN `ClubEvent` ce ON ce.`ClubID` = c.`ClubID`
            WHERE ce.`EventID` = ?
            ORDER BY c.`ClubID` ASC
            LIMIT 1
            """;
        return jdbc.query(sql, (rs, i) -> {
            ClubSummary c = new ClubSummary();
            c.setClubId(rs.getInt("ClubID"));
            c.setName(rs.getString("Name"));
            c.setDescription(rs.getString("Description"));
            return c;
        }, eventId).stream().findFirst();
    }

    public int countMembersForClub(int clubId) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM `UserClub` WHERE `ClubID` = ?", Integer.class, clubId);
        return n == null ? 0 : n;
    }

    public List<EventModel> findMoreEvents(int excludeEventId, int limit) {
        String sql = """
            SELECT `EventID`,`Organiser`,`Name`,`Description`,`Date`,
                   `Location`,`Capacity`,`Price`,`Status`,`ImageUrl`
            FROM `Event`
            WHERE `EventID` <> ? AND `Status` <> 'deleted' AND `Date` >= NOW()
            ORDER BY `Date` ASC
            LIMIT ?
            """;
        return jdbc.query(sql, rowMapper, excludeEventId, limit);
    }
}
