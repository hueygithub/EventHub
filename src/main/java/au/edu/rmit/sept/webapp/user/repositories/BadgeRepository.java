package au.edu.rmit.sept.webapp.user.repositories;

import au.edu.rmit.sept.webapp.user.models.BadgeModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class BadgeRepository {
    private final JdbcTemplate jdbc;

    public BadgeRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<BadgeModel> findByUserId(long userId) {
        String sql = """
            SELECT b.`BadgeID`, b.`Name`, b.`Description`, b.`ImageURL`
            FROM `UserBadge` ub
            JOIN `Badge` b ON b.`BadgeID` = ub.`BadgeID`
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
