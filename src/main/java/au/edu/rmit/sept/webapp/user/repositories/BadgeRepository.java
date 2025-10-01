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
}
