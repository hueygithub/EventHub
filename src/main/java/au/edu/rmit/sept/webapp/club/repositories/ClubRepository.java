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

    private final JdbcTemplate jdbc;

    public ClubRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // --- Organizer approvals ---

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

    public int countPendingOrganizers() {
        Integer n = jdbc.queryForObject(
            "SELECT COUNT(*) FROM userclub WHERE Status = 'pendingorganiser'",
            Integer.class
        );
        return n == null ? 0 : n;
    }

    public int updateUserclubStatus(Long userId, int clubId, String status) {
        String sql = "UPDATE userclub SET Status = ? WHERE UserID = ? AND ClubID = ?";
        return jdbc.update(sql, status, userId, clubId);
    }

    public void updateClubStatusIfPending(int clubId, String newStatus) {
        String sql = "UPDATE club SET Status = ? WHERE ClubID = ? AND Status = 'pending'";
        jdbc.update(sql, newStatus, clubId);
    }

    public int insertClubPending(String name, String description) {
        String sql = "INSERT INTO club (Name, Description, Status) VALUES (?, ?, 'pending')";
        jdbc.update(sql, name, description);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Integer.class);
    }

    public void addUserToClubWithStatus(Long userId, int clubId, String status) {
        String sql = "INSERT INTO userclub (UserID, ClubID, Status) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE Status=?";
        jdbc.update(sql, userId, clubId, status, status);
    }

    // --- Images (BLOB) ---

    public int setClubImage(int clubId, byte[] data, String contentType, String filename) {
        String sql = "UPDATE club SET ImageData = ?, ImageContentType = ?, ImageFilename = ? WHERE ClubID = ?";
        return jdbc.update(sql, data, contentType, filename, clubId);
    }

    public ClubImage fetchClubImage(int clubId) {
        String sql = "SELECT ImageData, ImageContentType, ImageFilename FROM club WHERE ClubID = ?";
        return jdbc.query(sql, ps -> ps.setInt(1, clubId), rs -> {
            if (rs.next()) {
                byte[] data = rs.getBytes("ImageData");
                String ct = rs.getString("ImageContentType");
                String fn = rs.getString("ImageFilename");
                if (data == null || data.length == 0) return null;
                return new ClubImage(data, ct, fn);
            }
            return null;
        });
    }

    public record ClubImage(byte[] data, String contentType, String filename) {}

    // --- Clubs listing ---

    public List<ClubModel> findAll() {
        String sql = "SELECT ClubID, Name, Description FROM club WHERE Status = 'active' ORDER BY Name ASC";
        return jdbc.query(sql, (rs, i) -> {
            ClubModel c = new ClubModel();
            c.setClubId(rs.getInt("ClubID"));
            c.setName(rs.getString("Name"));
            c.setDescription(rs.getString("Description"));
            return c;
        });
    }

    public ClubModel findById(int id) {
        String sql = "SELECT ClubID, Name, Description FROM club WHERE ClubID = ? AND Status = 'active'";
        return jdbc.queryForObject(sql, (rs, i) -> {
            ClubModel c = new ClubModel();
            c.setClubId(rs.getInt("ClubID"));
            c.setName(rs.getString("Name"));
            c.setDescription(rs.getString("Description"));
            return c;
        }, id);
    }

    public List<ClubModel> search(String q, String category) {
        StringBuilder sql = new StringBuilder("""
            SELECT ClubID, Name, Description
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
        return jdbc.query(sql.toString(), (rs, i) -> {
            ClubModel c = new ClubModel();
            c.setClubId(rs.getInt("ClubID"));
            c.setName(rs.getString("Name"));
            c.setDescription(rs.getString("Description"));
            return c;
        }, params.toArray());
    }

    /**
     * Search active clubs excluding any that the given user has already joined or organizes.
     * If q is provided, filter by name/description like the standard search.
     */
    public List<ClubModel> searchExcludingUser(String q, String category, long userId) {
        StringBuilder sql = new StringBuilder("""
            SELECT c.ClubID, c.Name, c.Description
            FROM club c
            WHERE c.Status = 'active'
              AND NOT EXISTS (
                  SELECT 1 FROM userclub uc
                  WHERE uc.ClubID = c.ClubID AND uc.UserID = ?
              )
        """);
        List<Object> params = new ArrayList<>();
        params.add(userId);
        if (q != null && !q.isBlank()) {
            sql.append(" AND (LOWER(c.Name) LIKE ? OR LOWER(c.Description) LIKE ?)");
            String like = "%" + q.toLowerCase() + "%";
            params.add(like);
            params.add(like);
        }
        sql.append(" ORDER BY c.Name ASC");
        return jdbc.query(sql.toString(), (rs, i) -> {
            ClubModel c = new ClubModel();
            c.setClubId(rs.getInt("ClubID"));
            c.setName(rs.getString("Name"));
            c.setDescription(rs.getString("Description"));
            return c;
        }, params.toArray());
    }

    public List<Map<String, Object>> suggestClubs(String q) {
        String sql = """
            SELECT ClubID, Name, Description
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
            return map;
        }, like, like);
    }

    public List<ClubModel> findClubsForUser(long userId) {
        String sql = """
            SELECT c.ClubID, c.Name, c.Description,
                   (CASE WHEN uc.Status = 'organiser' THEN 1 ELSE 0 END) AS IsOrganizer
            FROM userclub uc
            JOIN club c ON c.ClubID = uc.ClubID
            WHERE uc.UserID = ? AND c.Status = 'active' AND uc.Status IN ('organiser', 'member')
            ORDER BY IsOrganizer DESC, c.Name ASC
        """;
        return jdbc.query(sql, (rs, i) -> {
            ClubModel c = new ClubModel();
            c.setClubId(rs.getInt("ClubID"));
            c.setName(rs.getString("Name"));
            c.setDescription(rs.getString("Description"));
            c.setOrganizer(rs.getInt("IsOrganizer") == 1);
            return c;
        }, userId);
    }

    public boolean isUserMemberOfClub(Long userId, int clubId) {
        String sql = "SELECT COUNT(*) FROM userclub WHERE UserID = ? AND ClubID = ?";
        Integer count = jdbc.queryForObject(sql, Integer.class, userId, clubId);
        return count != null && count > 0;
    }

    public boolean isUserOrganizerOfClub(Long userId, int clubId) {
        String sql = "SELECT COUNT(*) FROM userclub WHERE UserID = ? AND ClubID = ? AND Status = 'organiser'";
        Integer count = jdbc.queryForObject(sql, Integer.class, userId, clubId);
        return count != null && count > 0;
    }

    public void addUserToClub(Long userId, int clubId) {
        String sql = "INSERT INTO userclub (UserID, ClubID, Status) VALUES (?, ?, 'member')";
        jdbc.update(sql, userId, clubId);
    }

    public boolean removeUserFromClub(Long userId, int clubId) {
        String sql = "DELETE FROM userclub WHERE UserID = ? AND ClubID = ?";
        return jdbc.update(sql, userId, clubId) > 0;
    }

    public List<ClubModel> findActiveClubsUserNotOrganizer(long userId) {
        String sql = """
            SELECT c.ClubID, c.Name, c.Description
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
            return c;
        }, userId);
    }

    public int updateClubDetails(int clubId, String name, String description) {
        String sql = "UPDATE club SET Name = ?, Description = ? WHERE ClubID = ? AND Status = 'active'";
        return jdbc.update(sql, name, description, clubId);
    }

    public int deleteAllMembershipsForClub(int clubId) {
        return jdbc.update("DELETE FROM userclub WHERE ClubID = ?", clubId);
    }

    public void awardOrganizerBadge(Long userId, int clubId) {
        String clubName = jdbc.queryForObject("SELECT Name FROM club WHERE ClubID = ?", String.class, clubId);
        if (clubName == null || clubName.isBlank()) return;
        String badgeName = "Organiser of " + clubName;
        String badgeDesc = "Awarded for becoming organiser of " + clubName;
        List<Long> found = jdbc.query("SELECT BadgeID FROM badge WHERE Name = ?",
                (rs, i) -> rs.getLong(1), badgeName);
        Long badgeId;
        if (found.isEmpty()) {
            String defaultImageURL = "/images/badges/organizer-badge.png"; // Default image URL for badges
            jdbc.update("INSERT INTO badge (Name, Description, ImageURL) VALUES (?, ?, ?)", badgeName, badgeDesc, defaultImageURL);
            badgeId = jdbc.queryForObject("SELECT BadgeID FROM badge WHERE Name = ?", Long.class, badgeName);
        } else {
            badgeId = found.get(0);
        }
        jdbc.update(
            "INSERT INTO userbadge (UserID, BadgeID) " +
            "SELECT ?, ? WHERE NOT EXISTS (" +
            "  SELECT 1 FROM userbadge WHERE UserID = ? AND BadgeID = ?" +
            ")",
            userId, badgeId, userId, badgeId
        );
    }

    public void removeOrganizerBadgeForClub(int clubId) {
        try {
            String clubName = getClubNameById(clubId);
            if (clubName == null || clubName.isBlank()) return;
            String badgeName = "Organiser of " + clubName;
            Long badgeId = null;
            try {
                badgeId = jdbc.queryForObject("SELECT BadgeID FROM badge WHERE Name = ?", Long.class, badgeName);
            } catch (Exception ignoredFind) { }
            if (badgeId == null) return;
            try { jdbc.update("DELETE FROM userbadge WHERE BadgeID = ?", badgeId); } catch (Exception ignoredDel) { }
            try {
                Integer cnt = jdbc.queryForObject("SELECT COUNT(*) FROM userbadge WHERE BadgeID = ?", Integer.class, badgeId);
                if (cnt != null && cnt == 0) {
                    jdbc.update("DELETE FROM badge WHERE BadgeID = ?", badgeId);
                }
            } catch (Exception ignoredCnt) { }
        } catch (Exception ignored) { }
    }

    public String getClubNameById(int clubId) {
        try {
            return jdbc.queryForObject("SELECT Name FROM club WHERE ClubID = ?", String.class, clubId);
        } catch (Exception e) {
            return null;
        }
    }

    public List<Long> listMemberIdsByClub(int clubId) {
        String sql = "SELECT UserID FROM userclub WHERE ClubID = ?";
        return jdbc.query(sql, ps -> ps.setInt(1, clubId), (rs, i) -> rs.getLong(1));
    }

    public int softDeleteClub(int clubId) {
        String sql = "UPDATE club SET Status = 'deleted' WHERE ClubID = ? AND Status <> 'deleted'";
        return jdbc.update(sql, clubId);
    }

    public int countActiveOrganizerRolesForUser(long userId) {
    String sql = """
        SELECT COUNT(*)
        FROM userclub uc
        JOIN club c ON c.ClubID = uc.ClubID
        WHERE uc.UserID = ? 
          AND uc.Status = 'organiser'
          AND c.Status = 'active'
        """;
        Integer n = jdbc.queryForObject(sql, Integer.class, userId);
        return n == null ? 0 : n;
    }

    public boolean userHasAnyOrganizerRole(long userId) {
        String sql = "SELECT EXISTS(SELECT 1 FROM userclub WHERE UserID = ? AND Status = 'organiser')";
        Boolean b = jdbc.queryForObject(sql, Boolean.class, userId);
        return Boolean.TRUE.equals(b);
    }

    public int countApprovedMembers(int clubId) {
        String sql = """
            SELECT COUNT(*) FROM userclub
            WHERE ClubID = ? AND Status IN ('member','approved','organiser')
        """;
        Integer n = jdbc.queryForObject(sql, Integer.class, clubId);
        return n != null ? n : 0;
    }
}


