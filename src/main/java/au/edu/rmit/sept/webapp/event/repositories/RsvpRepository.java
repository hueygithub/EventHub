/**
     * Repository for RSVP data access using JdbcTemplate.
     * Handles RSVP creation, deletion, ticket quantity, and event-user queries.
     */
    package au.edu.rmit.sept.webapp.event.repositories;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class RsvpRepository {

    /**
     * Gets the RSVP ID for a given user and event.
     * @param userId User ID
     * @param eventId Event ID
     * @return RSVP ID or null if not found
     */
    public Integer findRsvpIdByUserAndEvent(long userId, int eventId) {
    String sql = "SELECT RSVPId FROM `rsvp` WHERE `UserID` = ? AND `EventID` = ?";
        try {
            return jdbc.queryForObject(sql, Integer.class, userId, eventId);
        } catch (Exception e) {
            return null;
        }
    }
    private final JdbcTemplate jdbc;


    /**
     * Constructs an RsvpRepository with the required JdbcTemplate.
     * @param jdbc JdbcTemplate for database access
     */
    public RsvpRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }



    /**
     * Inserts or increments ticket quantity for a user/event RSVP.
     * @param userId User ID
     * @param eventId Event ID
     * @param quantity Number of tickets to add
     */
    public void addOrIncrementTickets(long userId, int eventId, int quantity) {
        // Try to update first
    String updateSql = "UPDATE `rsvp` SET `Quantity` = `Quantity` + ? WHERE `UserID` = ? AND `EventID` = ?";
        int updated = jdbc.update(updateSql, quantity, userId, eventId);
        if (updated == 0) {
            // No row existed, insert new
            String insertSql = "INSERT INTO `rsvp` (`UserID`, `EventID`, `Quantity`) VALUES (?, ?, ?)";
            jdbc.update(insertSql, userId, eventId, quantity);
        }
    }


    /**
     * Gets the ticket quantity for a user/event RSVP.
     * @param userId User ID
     * @param eventId Event ID
     * @return Ticket quantity (0 if none)
     */
    public int getTicketQuantity(long userId, int eventId) {
    String sql = "SELECT Quantity FROM `rsvp` WHERE `UserID` = ? AND `EventID` = ?";
        try {
            Integer qty = jdbc.queryForObject(sql, Integer.class, userId, eventId);
            return qty != null ? qty : 0;
        } catch (Exception e) {
            return 0;
        }
    }


    /**
     * Removes an RSVP if it exists.
     * @param userId User ID
     * @param eventId Event ID
     * @return true if a row was deleted, false otherwise
     */
    public boolean delete(long userId, int eventId) {
    String sql = "DELETE FROM `rsvp` WHERE `UserID` = ? AND `EventID` = ?";
        return jdbc.update(sql, userId, eventId) > 0;
    }


    /**
     * Checks if a user has already RSVPed for an event.
     * @param userId User ID
     * @param eventId Event ID
     * @return true if RSVP exists, false otherwise
     */
    public boolean exists(long userId, int eventId) {
    String sql = "SELECT COUNT(*) FROM `rsvp` WHERE `UserID` = ? AND `EventID` = ?";
        Integer count = jdbc.queryForObject(sql, Integer.class, userId, eventId);
        return count != null && count > 0;
    }


    /**
     * Counts the number of RSVPs for an event.
     * @param eventId Event ID
     * @return Number of RSVPs
     */
    public int countForEvent(int eventId) {
    String sql = "SELECT COUNT(*) FROM `rsvp` WHERE `EventID` = ?";
        Integer count = jdbc.queryForObject(sql, Integer.class, eventId);
        return count != null ? count : 0;
    }

    /**
     * Finds all event IDs a user has RSVPed for.
     * @param userId User ID
     * @return List of event IDs
     */
    public List<Integer> findEventIdsByUser(long userId) {
    String sql = "SELECT EventID FROM `rsvp` WHERE `UserID` = ?";
        return jdbc.queryForList(sql, Integer.class, userId);
    }

    /**
     * Finds the club ID associated with a given event ID.
     * @param eventId Event ID
     * @return Club ID or null if not found
     */
    public Integer findClubIdByEventId(int eventId) {
        String sql = "SELECT ClubID FROM clubevent WHERE EventID = ?";
        try {
            return jdbc.queryForObject(sql, Integer.class, eventId);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Counts the number of RSVPs a user has for events in a specific club.
     * @param userId User ID
     * @param clubId Club ID
     * @return Number of RSVPs
     */
    public int countRsvpsForUserInClub(long userId, int clubId) {
        String sql = "SELECT COUNT(*) FROM rsvp r " +
                     "JOIN clubevent ce ON r.EventID = ce.EventID " +
                     "WHERE r.UserID = ? AND ce.ClubID = ?";
        try {
            return jdbc.queryForObject(sql, Integer.class, userId, clubId);
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Finds the name of a club by its ID.
     * @param clubId Club ID
     * @return Club name or null if not found
     */
    public String findClubNameById(int clubId) {
        String sql = "SELECT Name FROM club WHERE ClubID = ?";
        try {
            return jdbc.queryForObject(sql, String.class, clubId);
        } catch (Exception e) {
            return null;
        }
    }
}
