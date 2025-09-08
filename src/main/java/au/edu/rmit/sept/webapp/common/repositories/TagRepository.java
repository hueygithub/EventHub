package au.edu.rmit.sept.webapp.common.repositories;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class TagRepository {

    private final JdbcTemplate jdbc;

    public TagRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<String> findAllNames() {
        String sql = "SELECT DISTINCT `Name` FROM `Tag` ORDER BY `Name`";
        return jdbc.query(sql, (rs, i) -> rs.getString(1));
    }
}
