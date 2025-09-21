package au.edu.rmit.sept.webapp.common.repositories;

import au.edu.rmit.sept.webapp.common.models.TagModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class TagRepository {

    private final JdbcTemplate jdbcTemplate;

    public TagRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<TagModel> findAll() {
        String sql = "SELECT TagID, Name FROM Tag";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            TagModel tag = new TagModel();
            tag.setId(rs.getLong("TagID"));
            tag.setName(rs.getString("Name"));
            return tag;
        });
    }

    public List<String> findAllNames() {
        String sql = "SELECT DISTINCT `Name` FROM `Tag` ORDER BY `Name`";
        return jdbcTemplate.query(sql, (rs, i) -> rs.getString(1));
    }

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
