package au.edu.rmit.sept.webapp.user.repositories;

import au.edu.rmit.sept.webapp.user.models.BadgeModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for badge-related database operations.
 * Provides methods to retrieve badges for a user.
 */
@Repository
public class BadgeRepository {
    private final JdbcTemplate jdbc;


    /**
     * Constructs a BadgeRepository with the required JdbcTemplate.
     * @param jdbc JdbcTemplate for database access
     */
    public BadgeRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }


    /**
     * Finds all badges awarded to a specific user.
     * @param userId User ID
     * @return List of BadgeModel for the user
     */
    public List<BadgeModel> findByUserId(long userId) {
        String sql = """
            SELECT b.`BadgeID`, b.`Name`, b.`Description`, b.`ImageURL`
            FROM `userbadge` ub
            JOIN `badge` b ON b.`BadgeID` = ub.`BadgeID`
            WHERE ub.`UserID` = ?
            ORDER BY b.`Name`
            """;
        return jdbc.query(sql, (rs, i) -> {
            BadgeModel b = new BadgeModel();
            b.setId(rs.getLong("BadgeID"));
            b.setName(rs.getString("Name"));
            b.setDescription(rs.getString("Description"));
            b.setImageURL(rs.getString("ImageURL"));
            return b;
        }, userId);
    }


    /**
     * Assigns a "Frequent Attendee" badge to a user for a specific club.
     * Creates the badge dynamically if it does not exist, using the club name.
     * @param userId User ID
     * @param clubId Club ID
     */
    public void assignFrequentUserBadgeForClub(long userId, int clubId) {
        // Fetch the club name
        String clubName = jdbc.queryForObject("SELECT Name FROM club WHERE ClubID = ?", String.class, clubId);
        if (clubName == null || clubName.isBlank()) {
            throw new IllegalArgumentException("Club name not found for ClubID: " + clubId);
        }

        String badgeName = "Frequent Attendee of " + clubName;
        String badgeDesc = "Awarded for RSVPing to 3 or more events from " + clubName;
        String badgeImageURL = "/images/badges/frequent-attendee.png"; // Example image URL

        // Check if the badge exists, create it if not
        List<Long> found = jdbc.query("SELECT BadgeID FROM badge WHERE Name = ?",
                (rs, i) -> rs.getLong(1), badgeName);
        Long badgeId;
        if (found.isEmpty()) {
            jdbc.update("INSERT INTO badge (Name, Description, ImageURL) VALUES (?, ?, ?)", badgeName, badgeDesc, badgeImageURL);
            badgeId = jdbc.queryForObject("SELECT BadgeID FROM badge WHERE Name = ?", Long.class, badgeName);
        } else {
            badgeId = found.get(0);
        }

        // Assign the badge to the user
        jdbc.update("INSERT IGNORE INTO userbadge (UserID, BadgeID) VALUES (?, ?)", userId, badgeId);
    }


    /**
     * Assigns an "Organizer" badge to a user for a specific club.
     * Creates the badge dynamically if it does not exist, using the club name.
     * @param userId User ID
     * @param clubId Club ID
     */
    public void assignOrganizerBadgeForClub(long userId, int clubId) {
        // Fetch the club name
        String clubName = jdbc.queryForObject("SELECT Name FROM club WHERE ClubID = ?", String.class, clubId);
        if (clubName == null || clubName.isBlank()) {
            throw new IllegalArgumentException("Club name not found for ClubID: " + clubId);
        }

        String badgeName = "Organizer of " + clubName;
        String badgeDesc = "Awarded for becoming an organizer of " + clubName;
        // Ensure the badge has an ImageURL when created
        String badgeImageURL = "/images/badges/organizer-badge.png";

        // Check if the badge exists, create it if not
        List<Long> found = jdbc.query("SELECT BadgeID FROM badge WHERE Name = ?",
                (rs, i) -> rs.getLong(1), badgeName);
        Long badgeId;
        if (found.isEmpty()) {
            jdbc.update("INSERT INTO badge (Name, Description, ImageURL) VALUES (?, ?, ?)", badgeName, badgeDesc, badgeImageURL);
            badgeId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        } else {
            badgeId = found.get(0);
        }

        // Assign the badge to the user
        jdbc.update("INSERT IGNORE INTO userbadge (UserID, BadgeID) VALUES (?, ?)", userId, badgeId);
    }


    /**
     * Assigns a "Frequent Organizer" badge to a user for a specific club.
     * Awarded to users who organize 3 or more events for the specified club.
     * @param userId User ID
     * @param clubId Club ID
     */
    public void assignFrequentOrganizerBadgeForClub(long userId, int clubId) {
        // Fetch the club name
        String clubName = jdbc.queryForObject("SELECT Name FROM club WHERE ClubID = ?", String.class, clubId);
        if (clubName == null || clubName.isBlank()) {
            throw new IllegalArgumentException("Club name not found for ClubID: " + clubId);
        }

        String badgeName = "Frequent Organizer of " + clubName;
        String badgeDesc = "Awarded for organizing 3 or more events for " + clubName;
        String badgeImageURL = "/images/badges/frequent-organizer.png";

        // Check if the badge exists, create it if not
        List<Long> found = jdbc.query("SELECT BadgeID FROM badge WHERE Name = ?",
                (rs, i) -> rs.getLong(1), badgeName);
        Long badgeId;
        if (found.isEmpty()) {
            jdbc.update("INSERT INTO badge (Name, Description, ImageURL) VALUES (?, ?, ?)", badgeName, badgeDesc, badgeImageURL);
            badgeId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        } else {
            badgeId = found.get(0);
        }

        // Check if the user qualifies for the badge
        int eventCount = jdbc.queryForObject(
            "SELECT COUNT(*) FROM event WHERE Organiser = ? AND ClubID = ?",
            Integer.class, userId, clubId
        );

        if (eventCount >= 3) {
            // Assign the badge to the user
            jdbc.update("INSERT IGNORE INTO userbadge (UserID, BadgeID) VALUES (?, ?)", userId, badgeId);
        }
    }
}
