
/**
 * Repository for club data access using JdbcTemplate.
 * Handles CRUD operations and queries for clubs and user-club relationships.
 */
package au.edu.rmit.sept.webapp.club.repositories;
import au.edu.rmit.sept.webapp.club.models.ClubModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class ClubRepository {

    /**
     * Finds all pending organizer requests (userclub.Status = 'pendingorganiser').
     */
    public List<Map<String, Object>> findPendingOrganizers() {
        String sql = """
            SELECT uc.UserID, uc.ClubID, u.Name AS UserName, c.Name AS ClubName
            FROM userclub uc
            JOIN users u ON u.UserID = uc.UserID
            JOIN club c ON c.ClubID = uc.ClubID
            WHERE uc.Status = 'pendingorganiser'
            ORDER BY c.Name, u.Name
        """;
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> map = new HashMap<>();
            map.put("userId", rs.getLong("UserID"));
            map.put("clubId", rs.getInt("ClubID"));
            map.put("userName", rs.getString("UserName"));
            map.put("clubName", rs.getString("ClubName"));
            return map;
        });
    }

    /**
     * Counts pending organizer requests.
     */
    public int countPendingOrganizers() {
        Integer n = jdbc.queryForObject(
            "SELECT COUNT(*) FROM userclub WHERE Status = 'pendingorganiser'",
            Integer.class
        );
        return n == null ? 0 : n;
    }

    /**
     * Updates the status of a userclub row.
     * @return number of rows updated
     */
    public int updateUserclubStatus(Long userId, int clubId, String status) {
        String sql = "UPDATE userclub SET Status = ? WHERE UserID = ? AND ClubID = ?";
        return jdbc.update(sql, status, userId, clubId);
    }

    /**
     * Updates the club status to 'active' if it is currently 'pending'.
     */
    public void updateClubStatusIfPending(int clubId, String newStatus) {
        String sql = "UPDATE club SET Status = ? WHERE ClubID = ? AND Status = 'pending'";
        jdbc.update(sql, newStatus, clubId);
    }

    /**
     * Inserts a new club with status 'pending'.
     * @return the new club's ID
     */
    public int insertClubPending(String name, String description) {
        String sql = "INSERT INTO club (Name, Description, Status) VALUES (?, ?, 'pending')";
        jdbc.update(sql, name, description);
        // Get the new club's ID
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Integer.class);
    }

    /**
     * Adds a user to a club with a specific status (e.g., 'pendingorganiser').
     */
    public void addUserToClubWithStatus(Long userId, int clubId, String status) {
        String sql = "INSERT INTO userclub (UserID, ClubID, Status) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE Status=?";
        jdbc.update(sql, userId, clubId, status, status);
    }
    private final JdbcTemplate jdbc;


    /**
     * Awards an organiser badge to the user for the given club.
     * Badge name format: "Organiser of <ClubName>".
     * - Creates the badge if it does not exist.
     * - Links it in userbadge (idempotent via INSERT IGNORE).
     */
    public void awardOrganizerBadge(Long userId, int clubId) {
        // Get club name
        String clubName = jdbc.queryForObject("SELECT Name FROM club WHERE ClubID = ?", String.class, clubId);
        if (clubName == null || clubName.isBlank()) return;

        String badgeName = "Organiser of " + clubName;
        String badgeDesc = "Awarded for becoming organiser of " + clubName;

        // Ensure badge exists
        List<Long> found = jdbc.query("SELECT BadgeID FROM badge WHERE Name = ?",
                (rs, i) -> rs.getLong(1), badgeName);
        Long badgeId;
        if (found.isEmpty()) {
            jdbc.update("INSERT INTO badge (Name, Description, ImageURL) VALUES (?, ?, NULL)", badgeName, badgeDesc);
            badgeId = jdbc.queryForObject("SELECT BadgeID FROM badge WHERE Name = ?", Long.class, badgeName);
        } else {
            badgeId = found.get(0);
        }

        // Link user to badge; avoid duplicates (portable SQL)
        jdbc.update(
            "INSERT INTO userbadge (UserID, BadgeID) " +
            "SELECT ?, ? WHERE NOT EXISTS (" +
            "  SELECT 1 FROM userbadge WHERE UserID = ? AND BadgeID = ?" +
            ")",
            userId, badgeId, userId, badgeId
        );
    }


    /**
     * Constructs a ClubRepository with the required JdbcTemplate.
     * @param jdbc JdbcTemplate for database access
     */
    public ClubRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }


    /**
     * Finds all clubs in the database.
     * @return List of all clubs
     */
        public List<ClubModel> findAll() {
            String sql = "SELECT ClubID, Name, Description, ImageURL FROM club WHERE Status = 'active' ORDER BY Name ASC";
        return jdbc.query(sql, (rs, i) -> {
            ClubModel c = new ClubModel();
            c.setClubId(rs.getInt("ClubID"));
            c.setName(rs.getString("Name"));
            c.setDescription(rs.getString("Description"));
            c.setImageURL(rs.getString("ImageURL"));
            return c;
        });
    }

    /**
     * Finds a club by its ID.
     * @param id Club ID
     * @return ClubModel for the given ID
     */
        public ClubModel findById(int id) {
            String sql = "SELECT ClubID, Name, Description, ImageURL FROM club WHERE ClubID = ? AND Status = 'active'";
        return jdbc.queryForObject(sql, (rs, i) -> {
            ClubModel c = new ClubModel();
            c.setClubId(rs.getInt("ClubID"));
            c.setName(rs.getString("Name"));
            c.setDescription(rs.getString("Description"));
            c.setImageURL(rs.getString("ImageURL"));
            return c;
        }, id);
    }

    /**
     * Searches for clubs by query and category.
     * @param q Search query (name/description)
     * @param category Category filter (unused)
     * @return List of matching clubs
     */
        public List<ClubModel> search(String q, String category) {
            StringBuilder sql = new StringBuilder("""
                SELECT ClubID, Name, Description, ImageURL
                FROM club
                WHERE 1=1 AND Status = 'active'
            """);
        List<Object> params = new ArrayList<>();

        if (q != null && !q.isBlank()) {
            sql.append(" AND (LOWER(Name) LIKE ? OR LOWER(Description) LIKE ?)");
            String like = "%" + q.toLowerCase() + "%";
            params.add(like);
            params.add(like);
        }

    sql.append(" ORDER BY Name ASC");
    Object[] args = params.toArray();
    return jdbc.query(sql.toString(), (rs, i) -> {
            ClubModel c = new ClubModel();
            c.setClubId(rs.getInt("ClubID"));
            c.setName(rs.getString("Name"));
            c.setDescription(rs.getString("Description"));
            c.setImageURL(rs.getString("ImageURL"));
            return c;
    }, args);
    }

    /**
     * Suggests clubs for autocomplete based on query string.
     * @param q Search query
     * @return List of club suggestions as maps
     */
        public List<Map<String, Object>> suggestClubs(String q) {
            String sql = """
                SELECT ClubID, Name, Description, ImageURL
                FROM club
                WHERE (LOWER(Name) LIKE ? OR LOWER(Description) LIKE ?) AND Status = 'active'
                ORDER BY Name ASC
                LIMIT 6
            """;
        String like = "%" + (q == null ? "" : q.toLowerCase()) + "%";
    return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> map = new HashMap<>();
            map.put("clubId", rs.getInt("ClubID"));
            map.put("name", rs.getString("Name"));
            map.put("description", rs.getString("Description"));
            map.put("imageURL", rs.getString("ImageURL"));
            return map;
    }, like, like);
    }

    /**
     * Finds all clubs a user is a member of.
     * @param userId User ID
     * @return List of clubs for the user
     */
        public List<ClubModel> findClubsForUser(long userId) {
                String sql = """
                    SELECT c.ClubID, c.Name, c.Description, c.ImageURL,
                           (CASE WHEN uc.Status = 'organiser' THEN 1 ELSE 0 END) AS IsOrganizer
                    FROM userclub uc
                    JOIN club c ON c.ClubID = uc.ClubID
                    WHERE uc.UserID = ? AND c.Status = 'active'
                    ORDER BY IsOrganizer DESC, c.Name ASC
                """;
            return jdbc.query(sql, (rs, i) -> {
                ClubModel c = new ClubModel();
                c.setClubId(rs.getInt("ClubID"));
                c.setName(rs.getString("Name"));
                c.setDescription(rs.getString("Description"));
                c.setImageURL(rs.getString("ImageURL"));
                c.setOrganizer(rs.getInt("IsOrganizer") == 1);
                return c;
            }, userId);
    }

    /**
     * Checks if a user is a member of a club.
     * @param userId User ID
     * @param clubId Club ID
     * @return true if user is a member, false otherwise
     */
        public boolean isUserMemberOfClub(Long userId, int clubId) {
            String sql = "SELECT COUNT(*) FROM userclub WHERE UserID = ? AND ClubID = ?";
        Integer count = jdbc.queryForObject(sql, Integer.class, userId, clubId);
        return count != null && count > 0;
    }

        /**
         * Checks if a user is an organiser of a club (Status = 'organiser').
         * @param userId User ID
         * @param clubId Club ID
         * @return true if user is organiser, false otherwise
         */
        public boolean isUserOrganizerOfClub(Long userId, int clubId) {
            String sql = "SELECT COUNT(*) FROM userclub WHERE UserID = ? AND ClubID = ? AND Status = 'organiser'";
            Integer count = jdbc.queryForObject(sql, Integer.class, userId, clubId);
            return count != null && count > 0;
        }

    /**
     * Adds a user to a club (sets status to 'member').
     * @param userId User ID
     * @param clubId Club ID
     */
        public void addUserToClub(Long userId, int clubId) {
            String sql = "INSERT INTO userclub (UserID, ClubID, Status) VALUES (?, ?, 'member')";
        jdbc.update(sql, userId, clubId);
    }

    /**
     * Removes a user from a club.
     * @param userId User ID
     * @param clubId Club ID
     * @return true if user was removed, false otherwise
     */
    public boolean removeUserFromClub(Long userId, int clubId) {
    String sql = "DELETE FROM userclub WHERE UserID = ? AND ClubID = ?";
        return jdbc.update(sql, userId, clubId) > 0;
    }

    /**
     * Returns active clubs for which the given user is NOT already an organiser
     * and does NOT currently have a pending organiser request.
     * (Excludes clubs where userclub.Status in ('organiser','pendingorganiser')).
     */
    public List<ClubModel> findActiveClubsUserNotOrganizer(long userId) {
        String sql = """
            SELECT c.ClubID, c.Name, c.Description, c.ImageURL
            FROM club c
            WHERE c.Status = 'active'
              AND NOT EXISTS (
                  SELECT 1 FROM userclub uc
                  WHERE uc.ClubID = c.ClubID
                    AND uc.UserID = ?
                    AND (uc.Status = 'organiser' OR uc.Status = 'pendingorganiser')
              )
            ORDER BY c.Name ASC
            """;
        return jdbc.query(sql, (rs, i) -> {
            ClubModel c = new ClubModel();
            c.setClubId(rs.getInt("ClubID"));
            c.setName(rs.getString("Name"));
            c.setDescription(rs.getString("Description"));
            c.setImageURL(rs.getString("ImageURL"));
            return c;
        }, userId);
    }

    /**
     * Updates club details: Name, Description, and ImageURL.
     * @return number of rows updated (0 if not found or not active)
     */
    public int updateClubDetails(int clubId, String name, String description, String imageURL) {
        String sql = "UPDATE club SET Name = ?, Description = ?, ImageURL = ? WHERE ClubID = ? AND Status = 'active'";
        return jdbc.update(sql, name, description, imageURL, clubId);
    }

    /**
     * Soft-deletes a club by setting Status = 'deleted'.
     * @return number of rows updated
     */
    public int softDeleteClub(int clubId) {
        String sql = "UPDATE club SET Status = 'deleted' WHERE ClubID = ? AND Status <> 'deleted'";
        return jdbc.update(sql, clubId);
    }

    /**
     * Removes the organiser badge ("Organiser of <ClubName>") for this club from all users.
     * If no users remain with the badge, deletes the badge record as well.
     * Best-effort: silently continues on errors.
     */
    public void removeOrganizerBadgeForClub(int clubId) {
        try {
            String clubName = getClubNameById(clubId);
            if (clubName == null || clubName.isBlank()) return;
            String badgeName = "Organiser of " + clubName;
            Long badgeId = null;
            try {
                badgeId = jdbc.queryForObject("SELECT BadgeID FROM badge WHERE Name = ?", Long.class, badgeName);
            } catch (Exception ignoredFind) { /* badge not found */ }
            if (badgeId == null) return;
            // Remove from all users
            try { jdbc.update("DELETE FROM userbadge WHERE BadgeID = ?", badgeId); } catch (Exception ignoredDel) { }
            // If unused, remove the badge itself
            try {
                Integer cnt = jdbc.queryForObject("SELECT COUNT(*) FROM userbadge WHERE BadgeID = ?", Integer.class, badgeId);
                if (cnt != null && cnt == 0) {
                    jdbc.update("DELETE FROM badge WHERE BadgeID = ?", badgeId);
                }
            } catch (Exception ignoredCnt) { }
        } catch (Exception ignored) { /* best-effort */ }
    }

    /** Returns club name without filtering by status (can be used after deletion). */
    public String getClubNameById(int clubId) {
        try {
            return jdbc.queryForObject("SELECT Name FROM club WHERE ClubID = ?", String.class, clubId);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Returns all user IDs that currently have a row in userclub for this club
     * (members and organisers). Used for cleanup/notifications on delete.
     */
    public java.util.List<Long> listMemberIdsByClub(int clubId) {
        String sql = "SELECT UserID FROM userclub WHERE ClubID = ?";
        return jdbc.query(sql, ps -> ps.setInt(1, clubId), (rs, i) -> {
            Object o = rs.getObject(1);
            return (o instanceof Number) ? ((Number) o).longValue() : null;
        });
    }

    /** Deletes all membership rows for a given club. */
    public int deleteAllMembershipsForClub(int clubId) {
        return jdbc.update("DELETE FROM userclub WHERE ClubID = ?", clubId);
    }
}