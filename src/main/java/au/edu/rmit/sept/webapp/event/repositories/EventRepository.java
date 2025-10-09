

/**
 * Repository for event data access using JdbcTemplate.
 * Handles queries for events, clubs, tags, RSVPs, and event search/filtering.
 */
package au.edu.rmit.sept.webapp.event.repositories;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.event.models.ClubSummary;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class EventRepository {


    /**
     * Returns the current available capacity for an event (capacity - RSVPs).
     * @param eventId Event ID
     * @return Number of available tickets
     */
    public int getAvailableCapacity(int eventId) {
    Integer capacity = jdbc.queryForObject("SELECT Capacity FROM event WHERE EventID = ?", Integer.class, eventId);
    Integer rsvpCount = jdbc.queryForObject("SELECT COUNT(*) FROM rsvp WHERE EventID = ?", Integer.class, eventId);
        if (capacity == null) return 0;
        return Math.max(0, capacity - (rsvpCount == null ? 0 : rsvpCount));
    }


    /**
     * Decrements the event's capacity by the given quantity.
     * @param eventId Event ID
     * @param quantity Number of tickets to decrement
     */
    public void decrementCapacity(int eventId, int quantity) {
    jdbc.update("UPDATE event SET Capacity = GREATEST(0, Capacity - ?) WHERE EventID = ?", quantity, eventId);
    }

    private final JdbcTemplate jdbc;
    private final EventRowMapper rowMapper = new EventRowMapper();


    /**
     * Constructs an EventRepository with the required JdbcTemplate.
     * @param jdbc JdbcTemplate for database access
     */
    public EventRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    /**
     * Inserts a new event into the Event table. Used for testing.
     * @param event EventModel to save
     */
    public void save(EventModel event) {
    String sql = "INSERT INTO event (Organiser, Name, Description, Date, Location, Capacity, Price, Status) " +
             "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        jdbc.update(sql,
            event.getOrganiser(),
            event.getName(),
            event.getDescription(),
            event.getDate(),
            event.getLocation(),
            event.getCapacity(),
            event.getPrice(),
            event.getStatus() != null ? event.getStatus().name().toLowerCase() : "active"
        );
    }

    /**
     * Creates a new event and returns its generated EventID.
     */
    public Integer createEvent(long organiserUserId,
                               String name,
                               String description,
                               LocalDateTime date,
                               String location,
                               Integer capacity,
                               BigDecimal price) {
        String sql = "INSERT INTO event (Organiser, Name, Description, Date, Location, Capacity, Price, Status) VALUES (?,?,?,?,?,?,?,?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        PreparedStatementCreator psc = con -> {
            var ps = con.prepareStatement(sql, new String[]{"EventID"});
            ps.setLong(1, organiserUserId);
            ps.setString(2, name);
            ps.setString(3, description);
            ps.setObject(4, date);
            ps.setString(5, location);
            if (capacity == null) ps.setObject(6, null); else ps.setInt(6, capacity);
            if (price == null) ps.setObject(7, null); else ps.setBigDecimal(7, price);
            ps.setString(8, "active");
            return ps;
        };
        jdbc.update(psc, keyHolder);
        Number key = keyHolder.getKey();
        return key != null ? key.intValue() : null;
    }

    /**
     * Legacy overload kept for backward compatibility with tests that still pass an imageUrl.
     * The imageUrl parameter is ignored as images are now stored as binary on the event record.
     */
    @Deprecated
    public Integer createEvent(long organiserUserId,
                               String name,
                               String description,
                               LocalDateTime date,
                               String location,
                               int capacity,
                               BigDecimal price,
                               String imageUrl) {
        // Delegate to the current implementation (imageUrl no longer stored)
        return createEvent(organiserUserId, name, description, date, location, Integer.valueOf(capacity), price);
    }

    /**
     * Links an event to a club in the clubevent table.
     */
    public int linkEventToClub(int clubId, int eventId) {
        String sql = "INSERT INTO clubevent (ClubID, EventID) VALUES (?, ?)";
        return jdbc.update(sql, clubId, eventId);
    }

    /**
     * Finds all visible (non-deleted, future) events.
     * @return List of EventModel
     */
    public List<EventModel> findAllVisible() {
     String sql = """
         SELECT e.`EventID`, e.`Organiser`, e.`Name`, e.`Description`, e.`Date`,
             e.`Location`, e.`Capacity`, e.`Price`, e.`Status`
         FROM `event` e
                 WHERE e.`Status` = 'active' AND e.`Date` >= NOW()
                     AND EXISTS (
                         SELECT 1
                         FROM `clubevent` ce
                         JOIN `club` c ON c.`ClubID` = ce.`ClubID`
                         WHERE ce.`EventID` = e.`EventID` AND c.`Status` = 'active'
                     )
         ORDER BY e.`Date` ASC
         """;
        return jdbc.query(sql, rowMapper);
    }

    /**
     * Searches for events by query, category, price, and date filters.
     * @param q Search query
     * @param category Category filter
     * @param price Price filter
     * @param dates Date filter
     * @return List of EventModel
     */
    public List<EventModel> search(String q, String category, String price, String dates) {
                StringBuilder sql = new StringBuilder("""
         SELECT e.`EventID`, e.`Organiser`, e.`Name`, e.`Description`, e.`Date`,
             e.`Location`, e.`Capacity`, e.`Price`, e.`Status`
         FROM `event` e
                 WHERE e.`Status` = 'active'
                     AND EXISTS (
                         SELECT 1 FROM `clubevent` ce
                         JOIN `club` c ON c.`ClubID` = ce.`ClubID`
                         WHERE ce.`EventID` = e.`EventID` AND c.`Status` = 'active'
                     )
         """);
        List<Object> params = new ArrayList<>();

    // dates (default: upcoming/future)
    if (dates != null && !dates.isBlank()) {
        switch (dates.toLowerCase()) {
        case "today" -> sql.append(
            " AND e.`Date` >= NOW() " +
            " AND e.`Date` < TIMESTAMPADD(DAY, 1, CURRENT_DATE) "
        );
        case "week" -> sql.append(
            " AND e.`Date` >= NOW() " +
            " AND e.`Date` < TIMESTAMPADD(DAY, 7, CURRENT_DATE) "
        );
        case "month" -> sql.append(
            " AND e.`Date` >= NOW() " +
            " AND MONTH(e.`Date`) = MONTH(CURDATE()) AND YEAR(e.`Date`) = YEAR(CURDATE()) "
        );
        default -> sql.append(" AND e.`Date` >= NOW() ");
        }
    } else {
        sql.append(" AND e.`Date` >= NOW() ");
    }


                // q over name/desc/location + tag LIKE (align with searchTopN)
        if (q != null && !q.isBlank()) {
            sql.append("""
                AND (
                  LOWER(e.`Name`) LIKE ?
                  OR LOWER(e.`Description`) LIKE ?
                                    OR LOWER(e.`Location`) LIKE ?
                                    OR EXISTS (
                                             SELECT 1
                                             FROM `eventtag` et
                                             JOIN `tag` t ON t.`TagID` = et.`TagID`
                                             WHERE et.`EventID` = e.`EventID`
                                                 AND LOWER(t.`Name`) LIKE ?
                                    )
                )
                """);
            String like = "%" + q.toLowerCase() + "%";
                        params.add(like); params.add(like); params.add(like); params.add(like);
        }

        // category via Tag (ignore "All")
        if (category != null && !category.isBlank() && !"all".equalsIgnoreCase(category)) {
            sql.append("""
                                AND EXISTS (
                                    SELECT 1
                                    FROM `eventtag` et
                                    JOIN `tag` t ON t.`TagID` = et.`TagID`
                                    WHERE et.`EventID` = e.`EventID`
                                        AND LOWER(t.`Name`) = ?
                                )
                """);
            params.add(category.toLowerCase());
        }

        // price
        if (price != null && !price.isBlank()) {
            if ("free".equalsIgnoreCase(price)) {
                sql.append(" AND (e.`Price` IS NULL OR e.`Price` = 0) ");
            } else if ("paid".equalsIgnoreCase(price)) {
                sql.append(" AND (e.`Price` IS NOT NULL AND e.`Price` > 0) ");
            }
        }

        sql.append(" ORDER BY e.`Date` ASC ");
        return jdbc.query(sql.toString(), params.toArray(), rowMapper);
    }

    /**
     * Finds an event by its ID.
     * @param id Event ID
     * @return Optional of EventModel
     */
    public Optional<EventModel> findById(int id) {
     String sql = """
         SELECT `EventID`,`Organiser`,`Name`,`Description`,`Date`,
             `Location`,`Capacity`,`Price`,`Status`
         FROM `event` WHERE `EventID`=?
         """;
        return jdbc.query(sql, rowMapper, id).stream().findFirst();
    }

    /**
     * Finds all tag names for a given event.
     * @param eventId Event ID
     * @return List of tag names
     */
    public List<String> findTagsByEventId(int eventId) {
        String sql = """
            SELECT t.`Name`
            FROM `tag` t
            JOIN `eventtag` et ON et.`TagID` = t.`TagID`
            WHERE et.`EventID` = ?
            ORDER BY t.`Name`
            """;
        return jdbc.query(sql, (rs, i) -> rs.getString(1), eventId);
    }

    /**
     * Finds TagID by exact name. Returns null if not found. Does not create new tags.
     */
    public Long findTagIdByName(String name) {
        if (name == null) return null;
        String trimmed = name.trim();
        if (trimmed.isEmpty()) return null;
        try {
            return jdbc.queryForObject("SELECT `TagID` FROM `tag` WHERE `Name` = ?", Long.class, trimmed);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Replaces an event's tags with the provided list of tag names.
     * Null list leaves existing tags untouched. Empty list clears all tags.
     * @return number of eventtag rows inserted
     */
    public int replaceEventTags(int eventId, List<String> tags) {
        if (tags == null) tags = java.util.List.of(); // treat null as clear all
        // Clear existing links
        jdbc.update("DELETE FROM `eventtag` WHERE `EventID` = ?", eventId);
        // Insert new links
        List<Long> tagIds = tags.stream()
                .filter(s -> s != null && !s.trim().isEmpty())
                .map(this::findTagIdByName) // only allow existing tags
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        int inserted = 0;
        for (Long tid : tagIds) {
            inserted += jdbc.update("INSERT INTO `eventtag` (`EventID`, `TagID`) VALUES (?, ?)", eventId, tid);
        }
        return inserted;
    }

    /**
     * Finds the primary club associated with an event.
     * @param eventId Event ID
     * @return ClubModel or null if none
     */
    public ClubModel findPrimaryClubByEventId(int eventId) {
        String sql = """
            SELECT c.ClubID, c.Name, c.Description
            FROM club c
            JOIN clubevent ce ON ce.ClubID = c.ClubID
            WHERE ce.EventID = ?
            LIMIT 1
        """;
        List<ClubModel> clubs = jdbc.query(sql, (rs, i) -> {
            ClubModel c = new ClubModel();
            c.setClubId(rs.getInt("ClubID"));
            c.setName(rs.getString("Name"));
            c.setDescription(rs.getString("Description"));
            return c;
        }, eventId);
        return clubs.isEmpty() ? null : clubs.get(0);
    }

    /** Returns all event IDs owned by a club (excluding deleted events). */
    public List<Integer> findEventIdsByClub(int clubId) {
        String sql = """
            SELECT ce.EventID
            FROM clubevent ce
            JOIN event e ON e.EventID = ce.EventID
            WHERE ce.ClubID = ? AND (e.Status IS NULL OR e.Status <> 'deleted')
        """;
        return jdbc.queryForList(sql, Integer.class, clubId);
    }

    /** Given a user and a set of events, returns those event IDs where the user is an organiser. */
    public List<Integer> findOrganizedEventIdsForUser(long userId, List<Integer> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) return List.of();
        // Build placeholders for IN clause
        String placeholders = String.join(",", java.util.Collections.nCopies(eventIds.size(), "?"));
        String sql = """
            SELECT DISTINCT ce.EventID
            FROM clubevent ce
            JOIN userclub uc ON uc.ClubID = ce.ClubID AND uc.UserID = ? AND uc.Status = 'organiser'
            WHERE ce.EventID IN (%s)
        """.formatted(placeholders);
        java.util.List<Object> params = new java.util.ArrayList<>();
        params.add(userId);
        params.addAll(eventIds);
        return jdbc.queryForList(sql, params.toArray(), Integer.class);
    }

    /**
     * Counts the number of members in a club.
     * @param clubId Club ID
     * @return Number of members
     */
    public int countMembersForClub(int clubId) {
    Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM `userclub` WHERE `ClubID` = ?", Integer.class, clubId);
        return n == null ? 0 : n;
    }

    /**
     * Finds more events, excluding a specific event, limited by count.
     * @param excludeEventId Event ID to exclude
     * @param limit Maximum number of events
     * @return List of EventModel
     */
    public List<EventModel> findMoreEvents(int excludeEventId, int limit) {
     String sql = """
         SELECT `EventID`,`Organiser`,`Name`,`Description`,`Date`,
             `Location`,`Capacity`,`Price`,`Status`
         FROM `event`
                 WHERE `EventID` <> ? AND `Status` = 'active' AND `Date` >= NOW()
                     AND EXISTS (
                         SELECT 1 FROM `clubevent` ce
                         JOIN `club` c ON c.`ClubID` = ce.`ClubID`
                         WHERE ce.`EventID` = `event`.`EventID` AND c.`Status` = 'active'
                     )
         ORDER BY `Date` ASC
         LIMIT ?
         """;
        return jdbc.query(sql, rowMapper, excludeEventId, limit);
    }

    /**
     * Finds highlighted events for a user based on their tags.
     * @param userId User ID
     * @param limit Maximum number of events
     * @return List of EventModel
     */
    public List<EventModel> findHighlightedByUser(int userId, int limit) {
         String sql = """
         SELECT e.`EventID`, e.`Organiser`, e.`Name`, e.`Description`, e.`Date`,
             e.`Location`, e.`Capacity`, e.`Price`, e.`Status`,
               COUNT(*) AS score
        FROM `event` e
        JOIN `eventtag` et ON et.`EventID` = e.`EventID`
        JOIN `usertag` ut ON ut.`TagID` = et.`TagID` AND ut.`UserID` = ?
                WHERE e.`Status` = 'active' AND e.`Date` >= NOW()
                    AND EXISTS (
                        SELECT 1 FROM `clubevent` ce
                        JOIN `club` c ON c.`ClubID` = ce.`ClubID`
                        WHERE ce.`EventID` = e.`EventID` AND c.`Status` = 'active'
                    )
        GROUP BY e.`EventID`
        ORDER BY score DESC, e.`Date` ASC
        LIMIT ?
        """;
    return jdbc.query(sql, rowMapper, userId, limit);
}

    /**
     * Finds upcoming events (future, non-deleted).
     * @param limit Maximum number of events
     * @return List of EventModel
     */
    public List<EventModel> findUpcoming(int limit) {
    String sql = """
        SELECT e.`EventID`, e.`Organiser`, e.`Name`, e.`Description`, e.`Date`,
               e.`Location`, e.`Capacity`, e.`Price`, e.`Status`
        FROM `event` e
                WHERE e.`Status` = 'active' AND e.`Date` > CONVERT_TZ(UTC_TIMESTAMP(6), 'UTC', 'Australia/Melbourne')

                    AND EXISTS (
                        SELECT 1 FROM `clubevent` ce
                        JOIN `club` c ON c.`ClubID` = ce.`ClubID`
                        WHERE ce.`EventID` = e.`EventID` AND c.`Status` = 'active'
                    )
        ORDER BY e.`Date` ASC
        LIMIT ?
        """;
    return jdbc.query(sql, rowMapper, limit);
}

    /**
     * Searches for top N events matching a query.
     * @param q Search query
     * @param limit Maximum number of events
     * @return List of EventModel
     */
    public List<EventModel> searchTopN(String q, int limit) {
    if (q == null || q.isBlank()) return List.of();

    String like = "%" + q.toLowerCase() + "%";
    String sql = """
                SELECT e.`EventID`, e.`Organiser`, e.`Name`, e.`Description`, e.`Date`,
                 e.`Location`, e.`Capacity`, e.`Price`, e.`Status`
                FROM `event` e
                WHERE e.`Status` = 'active' AND e.`Date` >= NOW()
                    AND EXISTS (
                        SELECT 1 FROM `clubevent` ce
                        JOIN `club` c ON c.`ClubID` = ce.`ClubID`
                        WHERE ce.`EventID` = e.`EventID` AND c.`Status` = 'active'
                    )
                    AND (
                             LOWER(e.`Name`) LIKE ?
                        OR LOWER(e.`Location`) LIKE ?
                        OR LOWER(e.`Description`) LIKE ?
                        OR EXISTS (
                                 SELECT 1
                                 FROM `eventtag` et
                                 JOIN `tag` t ON t.`TagID` = et.`TagID`
                                 WHERE et.`EventID` = e.`EventID`
                                     AND LOWER(t.`Name`) LIKE ?
                        )
                    )
                ORDER BY e.`Date` ASC
                LIMIT ?
                """;
    return jdbc.query(sql, rowMapper, like, like, like, like, limit);
}

    /**
     * Finds trending events based on RSVP count, price, and recency.
     * @param limit Maximum number of events
     * @return List of EventModel
     */
    public List<EventModel> findTrending(int limit) {
    String sql = """
            SELECT
                e.`EventID`, e.`Organiser`, e.`Name`, e.`Description`, e.`Date`,
        e.`Location`, e.`Capacity`, e.`Price`, e.`Status`
            FROM `event` e
            LEFT JOIN `rsvp` r ON r.`EventID` = e.`EventID`
                        WHERE e.`Status` = 'active' AND e.`Date` >= NOW()
                            AND EXISTS (
                                SELECT 1 FROM `clubevent` ce
                                JOIN `club` c ON c.`ClubID` = ce.`ClubID`
                                WHERE ce.`EventID` = e.`EventID` AND c.`Status` = 'active'
                            )
            GROUP BY e.`EventID`
                        ORDER BY
                                (COUNT(r.`RSVPID`) * 2)
                            + (CASE WHEN e.`Price` IS NULL OR e.`Price` = 0 THEN 1 ELSE 0 END)
                            + GREATEST(0, 30 - TIMESTAMPDIFF(DAY, NOW(), e.`Date`))/10
                            DESC,
              e.`Date` ASC
            LIMIT ?
            """;
        return jdbc.query(sql, rowMapper, limit);
    }

    /**
     * Finds upcoming events for a specific user.
     * @param userId User ID
     * @return List of EventModel
     */
    public List<EventModel> findUpcomingForUser(long userId) {
    String sql = """
        SELECT e.`EventID`, e.`Organiser`, e.`Name`, e.`Description`, e.`Date`,
                 e.`Location`, e.`Capacity`, e.`Price`, e.`Status`,
                 r.`Quantity` AS Quantity
                FROM `rsvp` r
                JOIN `event` e ON e.`EventID` = r.`EventID`
                WHERE r.`UserID` = ?
                    AND e.`Date` > CONVERT_TZ(UTC_TIMESTAMP(6), 'UTC', 'Australia/Melbourne')
                    AND EXISTS (
                        SELECT 1 FROM `clubevent` ce
                        JOIN `club` c ON c.`ClubID` = ce.`ClubID`
                        WHERE ce.`EventID` = e.`EventID` AND c.`Status` = 'active'
                    )
                ORDER BY e.`Date` ASC
                """;
        return jdbc.query(sql, rowMapper, userId);
}

    /**
     * Finds past events for a specific user.
     * @param userId User ID
     * @return List of EventModel
     */
    public List<EventModel> findPastForUser(long userId) {
    String sql = """
        SELECT e.`EventID`, e.`Organiser`, e.`Name`, e.`Description`, e.`Date`,
                 e.`Location`, e.`Capacity`, e.`Price`, e.`Status`,
                 r.`Quantity` AS Quantity
                FROM `rsvp` r
                JOIN `event` e ON e.`EventID` = r.`EventID`
                WHERE r.`UserID` = ?
                    AND e.`Date` < CONVERT_TZ(UTC_TIMESTAMP(6), 'UTC', 'Australia/Melbourne')

                    AND EXISTS (
                        SELECT 1 FROM `clubevent` ce
                        JOIN `club` c ON c.`ClubID` = ce.`ClubID`
                        WHERE ce.`EventID` = e.`EventID` AND c.`Status` = 'active'
                    )
                ORDER BY e.`Date` DESC
                """;
        return jdbc.query(sql, rowMapper, userId);
}

    /**
     * Finds upcoming events for a specific club.
     * @param clubId Club ID
     * @return List of EventModel
     */
    public List<EventModel> findUpcomingEventsForClub(int clubId) {
    String sql = """
        SELECT e.`EventID`, e.`Organiser`, e.`Name`, e.`Description`, e.`Date`,
                 e.`Location`, e.`Capacity`, e.`Price`, e.`Status`
        FROM `event` e
        JOIN `clubevent` ce ON ce.`EventID` = e.`EventID`
        JOIN `club` c ON c.`ClubID` = ce.`ClubID` AND c.`Status` = 'active'
        WHERE ce.`ClubID` = ?
            AND e.`Status` = 'active'
            AND e.`Date` >= CONVERT_TZ(UTC_TIMESTAMP(6), 'UTC', 'Australia/Melbourne')
        ORDER BY e.`Date` ASC
    """;
    return jdbc.query(sql, rowMapper, clubId);
}


    /**
     * Checks whether the given user is an organiser for ANY club that owns the event.
     * @param userId User ID
     * @param eventId Event ID
     * @return true if organiser relationship exists
     */
    public boolean isOrganizerForEvent(long userId, int eventId) {
        String sql = """
            SELECT 1
            FROM userclub uc
            JOIN clubevent ce ON ce.ClubID = uc.ClubID
            WHERE ce.EventID = ? AND uc.UserID = ? AND uc.Status = 'organiser'
            LIMIT 1
        """;
        try {
            Integer one = jdbc.queryForObject(sql, Integer.class, eventId, userId);
            return one != null && one == 1;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Updates editable fields for an event (no-op if deleted).
     * @return number of rows updated
     */
    public int updateEventDetails(int eventId,
                                  String name,
                                  String description,
                                  LocalDateTime date,
                                  String location,
                                  Integer capacity,
                                  BigDecimal price) {
        String sql = """
            UPDATE event
            SET Name = ?, Description = ?, Date = ?, Location = ?, Capacity = ?, Price = ?
            WHERE EventID = ? AND Status <> 'deleted'
        """;
        return jdbc.update(sql, name, description, date, location, capacity, price, eventId);
    }

    /**
     * Soft-deletes an event by setting Status = 'deleted'.
     */
    public int softDeleteEvent(int eventId) {
        String sql = "UPDATE event SET Status = 'deleted' WHERE EventID = ?";
        return jdbc.update(sql, eventId);
    }

    /**
     * Returns all user IDs who RSVPed for the event.
     */
    public List<Long> listRsvpUserIdsByEvent(int eventId) {
        String sql = "SELECT DISTINCT UserID FROM rsvp WHERE EventID = ?";
        return jdbc.query(sql, (rs, i) -> rs.getLong(1), eventId);
    }

    /**
     * Deletes all RSVPs for an event.
     */
    public int deleteAllRsvpsForEvent(int eventId) {
        String sql = "DELETE FROM rsvp WHERE EventID = ?";
        return jdbc.update(sql, eventId);
    }

    /**
     * Gets the event name by ID (null if not found).
     */
    public String getEventNameById(int eventId) {
        String sql = "SELECT Name FROM event WHERE EventID = ?";
        try {
            return jdbc.queryForObject(sql, String.class, eventId);
        } catch (Exception e) {
            return null;
        }
    }

    /** Returns organiser userId for an event, or null if not found. */
    public Long getOrganiserIdByEventId(int eventId) {
        try {
            return jdbc.queryForObject("SELECT Organiser FROM event WHERE EventID = ?", Long.class, eventId);
        } catch (Exception e) {
            return null;
        }
    }

    /** Returns user IDs that have any of the provided tag names. */
    public java.util.List<Long> listUserIdsWithAnyTags(java.util.List<String> tagNames) {
        if (tagNames == null || tagNames.isEmpty()) return java.util.List.of();
        String placeholders = String.join(",", java.util.Collections.nCopies(tagNames.size(), "?"));
        String sql = ("""
            SELECT DISTINCT ut.UserID
            FROM usertag ut
            JOIN tag t ON t.TagID = ut.TagID
            WHERE LOWER(t.Name) IN (%s)
        """.formatted(placeholders));
        java.util.List<Object> params = new java.util.ArrayList<>();
        for (String n : tagNames) params.add(n == null ? null : n.toLowerCase());
        return jdbc.query(sql, params.toArray(), (rs, i) -> {
            Object o = rs.getObject(1);
            return (o instanceof Number) ? ((Number) o).longValue() : null;
        });
    }

    /** Returns events starting within the next given hours (id and name). */
    public java.util.List<java.util.Map<String,Object>> findEventsStartingSoon(int hoursAhead) {
        String sql = """
            SELECT EventID, Name
            FROM event
            WHERE Status = 'active'
              AND Date >= NOW()
              AND Date < DATE_ADD(NOW(), INTERVAL ? HOUR)
        """;
        return jdbc.query(sql, ps -> ps.setInt(1, hoursAhead), (rs, i) -> {
            java.util.Map<String,Object> m = new java.util.HashMap<>();
            m.put("eventId", rs.getInt("EventID"));
            m.put("name", rs.getString("Name"));
            return m;
        });
    }

    /** Stores the event image bytes and metadata into the event table. */
    public int setEventImage(int eventId, byte[] data, String contentType, String filename) {
        String sql = "UPDATE event SET ImageData = ?, ImageContentType = ?, ImageFilename = ? WHERE EventID = ?";
        return jdbc.update(sql, data, contentType, filename, eventId);
    }

    /** Returns image bytes and content type for an event, or null if none. */
    public EventImage fetchEventImage(int eventId) {
        String sql = "SELECT ImageData, ImageContentType, ImageFilename FROM event WHERE EventID = ?";
        return jdbc.query(sql, ps -> ps.setInt(1, eventId), rs -> {
            if (rs.next()) {
                byte[] data = rs.getBytes("ImageData");
                String ct = rs.getString("ImageContentType");
                String fn = rs.getString("ImageFilename");
                if (data == null || data.length == 0) return null;
                return new EventImage(data, ct, fn);
            }
            return null;
        });
    }

    /** Simple DTO holder for image streaming */
    public record EventImage(byte[] data, String contentType, String filename) {}

    /* --------------------------- Attendees (CSV export) --------------------------- */

    /** Simple row for attendee export */
    public record AttendeeRow(String name, String email, Integer quantity) {}

    /** Returns attendee rows (name, email, quantity) for an event. */
    public java.util.List<AttendeeRow> listAttendeesByEvent(int eventId) {
        String sql = """
            SELECT u.Name AS Name, u.Email AS Email, r.Quantity AS Quantity
            FROM rsvp r
            JOIN users u ON u.UserID = r.UserID
            WHERE r.EventID = ?
            ORDER BY u.Name ASC
        """;
        return jdbc.query(sql, (rs, i) -> new AttendeeRow(
            rs.getString("Name"),
            rs.getString("Email"),
            Integer.valueOf(rs.getInt("Quantity"))
        ), eventId);
    }


}

