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

    public ClubRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<ClubModel> findAll() {
        String sql = "SELECT ClubID, Name, Description, ImageURL FROM Club ORDER BY Name ASC";
        return jdbc.query(sql, (rs, i) -> {
            ClubModel c = new ClubModel();
            c.setClubId(rs.getInt("ClubID"));
            c.setName(rs.getString("Name"));
            c.setDescription(rs.getString("Description"));
            c.setImageURL(rs.getString("ImageURL"));
            return c;
        });
    }

    public ClubModel findById(int id) {
        String sql = "SELECT ClubID, Name, Description, ImageURL FROM Club WHERE ClubID = ?";
        return jdbc.queryForObject(sql, (rs, i) -> {
            ClubModel c = new ClubModel();
            c.setClubId(rs.getInt("ClubID"));
            c.setName(rs.getString("Name"));
            c.setDescription(rs.getString("Description"));
            c.setImageURL(rs.getString("ImageURL"));
            return c;
        }, id);
    }

    public List<ClubModel> search(String q, String category) {
        StringBuilder sql = new StringBuilder("""
            SELECT ClubID, Name, Description, ImageURL
            FROM Club
            WHERE 1=1
        """);
        List<Object> params = new ArrayList<>();

        if (q != null && !q.isBlank()) {
            sql.append(" AND (LOWER(Name) LIKE ? OR LOWER(Description) LIKE ?)");
            String like = "%" + q.toLowerCase() + "%";
            params.add(like);
            params.add(like);
        }

        sql.append(" ORDER BY Name ASC");
        return jdbc.query(sql.toString(), params.toArray(), (rs, i) -> {
            ClubModel c = new ClubModel();
            c.setClubId(rs.getInt("ClubID"));
            c.setName(rs.getString("Name"));
            c.setDescription(rs.getString("Description"));
            c.setImageURL(rs.getString("ImageURL"));
            return c;
        });
    }

    public List<Map<String, Object>> suggestClubs(String q) {
        String sql = """
            SELECT ClubID, Name, Description, ImageURL
            FROM Club
            WHERE (LOWER(Name) LIKE ? OR LOWER(Description) LIKE ?)
            ORDER BY Name ASC
            LIMIT 6
        """;
        String like = "%" + (q == null ? "" : q.toLowerCase()) + "%";
        return jdbc.query(sql, new Object[]{like, like}, (rs, i) -> {
            Map<String, Object> map = new HashMap<>();
            map.put("clubId", rs.getInt("ClubID"));
            map.put("name", rs.getString("Name"));
            map.put("description", rs.getString("Description"));
            map.put("imageURL", rs.getString("ImageURL"));
            return map;
        });
    }

    public List<ClubModel> findClubsForUser(long userId) {
        String sql = """
            SELECT c.ClubID, c.Name, c.Description, c.ImageURL
            FROM UserClub uc
            JOIN Club c ON c.ClubID = uc.ClubID
            WHERE uc.UserID = ?
            ORDER BY c.Name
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

    public boolean isUserMemberOfClub(Long userId, int clubId) {
        String sql = "SELECT COUNT(*) FROM UserClub WHERE UserID = ? AND ClubID = ?";
        Integer count = jdbc.queryForObject(sql, Integer.class, userId, clubId);
        return count != null && count > 0;
    }

    public void addUserToClub(Long userId, int clubId) {
        String sql = "INSERT INTO UserClub (UserID, ClubID, Status) VALUES (?, ?, 'member')";
        jdbc.update(sql, userId, clubId);
    }

    public boolean removeUserFromClub(Long userId, int clubId) {
        String sql = "DELETE FROM UserClub WHERE UserID = ? AND ClubID = ?";
        return jdbc.update(sql, userId, clubId) > 0;
    }

    /** Check if user is an organizer/organiser (accept both spellings) */
    public boolean isUserOrganizerOfClub(Long userId, int clubId) {
        String sql = """
            SELECT COUNT(*)
            FROM UserClub
            WHERE UserID = ? AND ClubID = ?
              AND LOWER(Status) IN ('organiser','organizer')
        """;
        Integer count = jdbc.queryForObject(sql, Integer.class, userId, clubId);
        return count != null && count > 0;
    }
}