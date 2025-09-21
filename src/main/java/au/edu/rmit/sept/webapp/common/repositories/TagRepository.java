
/**
 * Repository for tag data access using JdbcTemplate.
 * Handles queries for tag models and tag names, including user-specific tags.
 */
package au.edu.rmit.sept.webapp.common.repositories;

import au.edu.rmit.sept.webapp.common.models.TagModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class TagRepository {

    private final JdbcTemplate jdbcTemplate;


    /**
     * Constructs a TagRepository with the required JdbcTemplate.
     * @param jdbcTemplate JdbcTemplate for database access
     */
    public TagRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }


    /**
     * Finds all tags in the database.
     * @return List of TagModel objects
     */
    public List<TagModel> findAll() {
        String sql = "SELECT TagID, Name FROM Tag";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            TagModel tag = new TagModel();
            tag.setId(rs.getLong("TagID"));
            tag.setName(rs.getString("Name"));
            return tag;
        });
    }


    /**
     * Finds all unique tag names in the database.
     * @return List of tag names
     */
    public List<String> findAllNames() {
        String sql = "SELECT DISTINCT `Name` FROM `Tag` ORDER BY `Name`";
        return jdbcTemplate.query(sql, (rs, i) -> rs.getString(1));
    }


    /**
     * Finds all tag names associated with a specific user.
     * @param userId User ID
     * @return List of tag names for the user
     */
    public List<String> findNamesByUserId(long userId) {
        String sql = """
            SELECT t.`Name`
            FROM `UserTag` ut
            JOIN `Tag` t ON t.`TagID` = ut.`TagID`
            WHERE ut.`UserID` = ?
            ORDER BY t.`Name`
        """;
        return jdbcTemplate.query(sql, (rs, i) -> rs.getString(1), userId);
    }
}
