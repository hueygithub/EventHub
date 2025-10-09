package au.edu.rmit.sept.webapp.user.repositories;

import au.edu.rmit.sept.webapp.user.models.TagModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@Import(TagRepository.class)
@ActiveProfiles("test")
class TagRepositoryTest {

    @Autowired
    private TagRepository repo;

    // Handy: direct JDBC assertions when needed
    @Autowired
    private JdbcTemplate jdbc;

    @Nested
    @DisplayName("Read queries")
    class Reads {

        @Test
        @DisplayName("findAll returns mapped TagModel rows")
        void findAll_returnsRows() {
            List<TagModel> all = repo.findAll();

            assertThat(all).isNotEmpty();
            // seeded tags include Music, Tech, Film...
            assertThat(all.stream().map(TagModel::getName))
                    .contains("Music", "Tech", "Film");
            // basic mapping sanity (id + name set)
            assertThat(all.get(0).getId()).isNotNull();
            assertThat(all.get(0).getName()).isNotBlank();
        }

        @Test
        @DisplayName("findAllNames returns DISTINCT + sorted names")
        void findAllNames_distinctAndSorted() {
            List<String> names = repo.findAllNames();

            assertThat(names).isNotEmpty();
            // Distinct-ness: same as size of its set
            assertThat(names).doesNotHaveDuplicates();
            // Spot-check expected items
            assertThat(names).contains("Music", "Tech", "Film", "Food", "Culture");
            // Sorted check: list equals its sorted copy
            assertThat(names).isSorted();
        }

        @Test
        @DisplayName("findNamesByUserId returns tag names for an existing user (alphabetical)")
        void findNamesByUserId_existingUser() {
            // In your seed: User 1 has TagIDs (2=Tech, 6=Film)
            // ORDER BY Name → ["Film","Tech"]
            List<String> names = repo.findNamesByUserId(1L);

            assertThat(names).containsExactly("Film", "Tech");
        }

        @Test
        @DisplayName("findNamesByUserId returns empty for user with no tags or unknown user")
        void findNamesByUserId_noneOrUnknown() {
            assertThat(repo.findNamesByUserId(9999L)).isEmpty();
        }
    }

    @Nested
    @DisplayName("Write operations")
    class Writes {

        @Test
        @DisplayName("deleteAllByUserId removes all links for a user")
        void deleteAllByUserId_removesLinks() {
            // precondition sanity: user 1 has tags
            assertThat(repo.findNamesByUserId(1L)).isNotEmpty();

            repo.deleteAllByUserId(1L);

            assertThat(repo.findNamesByUserId(1L)).isEmpty();
            // optionally verify at SQL level
            Integer cnt = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM usertag WHERE UserID = ?",
                    Integer.class, 1L);
            assertThat(cnt).isZero();
        }

        @Test
        @DisplayName("insertAll de-dupes, trims, ignores blanks using only existing tags (no new tag rows created)")
        void insertAll_dedupes_trims_noNewTagsCreated() {
            Long userId = 2L;

            // Ensure clean slate for this user
            repo.deleteAllByUserId(userId);
            assertThat(repo.findNamesByUserId(userId)).isEmpty();

            // Count current number of tag rows BEFORE insertAll
            Integer tagRowsBefore = jdbc.queryForObject("SELECT COUNT(*) FROM tag", Integer.class);

            // Use only tags that are already seeded in data.sql: e.g., Tech, Film, Music
            repo.insertAll(userId, List.of(" Tech ", "Film", "Tech", "", "  ", "Music"));

            // Names are ordered alphabetically by the query in findNamesByUserId
            List<String> names = repo.findNamesByUserId(userId);
            assertThat(names).containsExactlyInAnyOrder("Film", "Music", "Tech");

            // Exactly one link per unique tag for this user
            Integer userLinks = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM usertag WHERE UserID = ?",
                    Integer.class, userId
            );
            assertThat(userLinks).isEqualTo(3);

            // No new tag rows should have been created
            Integer tagRowsAfter = jdbc.queryForObject("SELECT COUNT(*) FROM tag", Integer.class);
            assertThat(tagRowsAfter).isEqualTo(tagRowsBefore);
        }

        @Test
        @DisplayName("insertAll with null or empty list is a no-op")
        void insertAll_nullOrEmpty_noop() {
            Long userId = 3L;
            repo.deleteAllByUserId(userId);

            repo.insertAll(userId, null);
            repo.insertAll(userId, List.of());

            assertThat(repo.findNamesByUserId(userId)).isEmpty();
        }

        @Test
        @DisplayName("insertAll creates a missing tag and links it to the user")
        void insertAll_createsNewTags() {
            Long userId = 2L;

            // Ensure clean slate for this user
            repo.deleteAllByUserId(userId);
            assertThat(repo.findNamesByUserId(userId)).isEmpty();

            // Count current number of tag rows BEFORE insertAll
            Integer tagRowsBefore = jdbc.queryForObject("SELECT COUNT(*) FROM tag", Integer.class);

            // Use a tag that doesn't exist in the DB (pick a unique name if your suite runs in a shared context)
            String newTag = "TestTag";
            repo.insertAll(userId, List.of(newTag));

            // Verify the user now has exactly that tag
            List<String> names = repo.findNamesByUserId(userId);
            assertThat(names).containsExactly(newTag);

            // Tag table should have grown by 1
            Integer tagRowsAfter = jdbc.queryForObject("SELECT COUNT(*) FROM tag", Integer.class);
            assertThat(tagRowsAfter).isEqualTo(tagRowsBefore + 1);

            // And the link in usertag should exist exactly once
            Integer linkCount = jdbc.queryForObject("""
        SELECT COUNT(*)
        FROM usertag ut
        JOIN tag t ON t.TagID = ut.TagID
        WHERE ut.UserID = ? AND t.Name = ?
        """, Integer.class, userId, newTag);
            assertThat(linkCount).isEqualTo(1);
        }
    }
}
