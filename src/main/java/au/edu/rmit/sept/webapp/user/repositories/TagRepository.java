package au.edu.rmit.sept.webapp.user.repositories;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;
import au.edu.rmit.sept.webapp.user.models.TagModel;

/**
 * Repository class for handling tag-related database operations for users.
 */
@Repository
public class TagRepository {
	private final JdbcTemplate jdbc;

	public TagRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	/**
	 * Finds tag names for a given user ID.
	 * @param userId User ID
	 * @return List of tag names
	 */
	public List<String> findNamesByUserId(Long userId) {
		String sql = "SELECT t.Name FROM usertag ut JOIN tag t ON ut.TagID = t.TagID WHERE ut.UserID = ?";
		return jdbc.query(sql, (rs, rowNum) -> rs.getString("Name"), userId);
	}


    /**
     * Finds all tags in the database.
     * @return List of TagModel objects
     */
    public List<TagModel> findAll() {
    String sql = "SELECT TagID, Name FROM tag";
        return jdbc.query(sql, (rs, rowNum) -> {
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
    String sql = "SELECT DISTINCT `Name` FROM `tag` ORDER BY `Name`";
        return jdbc.query(sql, (rs, i) -> rs.getString(1));
    }
}
