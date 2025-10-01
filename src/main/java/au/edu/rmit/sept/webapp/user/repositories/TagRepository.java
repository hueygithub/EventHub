package au.edu.rmit.sept.webapp.user.repositories;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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
     */
    public List<String> findNamesByUserId(Long userId) {
        String sql = """
            SELECT t.Name
            FROM usertag ut
            JOIN tag t ON ut.TagID = t.TagID
            WHERE ut.UserID = ?
            ORDER BY t.Name
        """;
        return jdbc.query(sql, (rs, rowNum) -> rs.getString("Name"), userId);
    }

    /**
     * Finds all tags in the database.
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
     */
    public List<String> findAllNames() {
        String sql = "SELECT DISTINCT `Name` FROM `tag` ORDER BY `Name`";
        return jdbc.query(sql, (rs, i) -> rs.getString(1));
    }

    // ---------------------------
    // Added methods used by controller
    // ---------------------------

    /**
     * Delete all tag links for a user (from usertag).
     */
    public void deleteAllByUserId(Long userId) {
        jdbc.update("DELETE FROM usertag WHERE UserID = ?", userId);
    }

    /**
     * Insert (link) the given tag names for the user.
     * - Ensures each tag exists in 'tag' table (creates if missing)
     * - Inserts rows into 'usertag' for (userId, tagId)
     */
    public void insertAll(Long userId, List<String> tagNames) {
        if (tagNames == null || tagNames.isEmpty()) return;

        // de-dup while preserving order
        Set<String> unique = new LinkedHashSet<>();
        for (String n : tagNames) {
            if (n != null) {
                String t = n.trim();
                if (!t.isEmpty()) unique.add(t);
            }
        }
        if (unique.isEmpty()) return;

        // resolve TagIDs (create if missing)
        List<Long> tagIds = new ArrayList<>(unique.size());
        for (String name : unique) {
            Long id = findTagIdByName(name);
            if (id == null) id = insertTag(name);
            tagIds.add(id);
        }

        // batch insert into usertag
        jdbc.batchUpdate(
                "INSERT INTO usertag (UserID, TagID) VALUES (?, ?)",
                tagIds,
                tagIds.size(),
                (ps, tagId) -> {
                    ps.setLong(1, userId);
                    ps.setLong(2, tagId);
                }
        );
    }

    // ---------------------------
    // Helpers
    // ---------------------------

    private Long findTagIdByName(String name) {
        List<Long> ids = jdbc.query(
                "SELECT TagID FROM tag WHERE Name = ?",
                (rs, rowNum) -> rs.getLong("TagID"),
                name
        );
        return ids.isEmpty() ? null : ids.get(0);
    }

    private Long insertTag(String name) {
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO tag (Name) VALUES (?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, name);
            return ps;
        }, kh);
        Number key = kh.getKey();
        return (key == null) ? findTagIdByName(name) : key.longValue();
    }
}
