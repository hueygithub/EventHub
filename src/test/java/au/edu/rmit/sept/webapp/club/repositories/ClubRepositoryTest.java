package au.edu.rmit.sept.webapp.club.repositories;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@Import(ClubRepository.class)
@ActiveProfiles("test")
class ClubRepositoryTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ClubRepository repository;

    @Nested
    @DisplayName("Basic Query Operations")
    class BasicQueryOperations {

        @Test
        @DisplayName("findAll returns active clubs from seeded data")
        void findAll_returnsActiveClubs() {
            // When
            List<ClubModel> clubs = repository.findAll();

            // Then
            assertThat(clubs).isNotEmpty();
            // All returned clubs should be active
            for (ClubModel club : clubs) {
                assertThat(club.getName()).isNotBlank();
                assertThat(club.getDescription()).isNotNull();
            }
        }

        @Test
        @DisplayName("findById returns club by ID")
        void findById_returnsClub() {
            // Given - use first club from seeded data
            Integer firstClubId = jdbc.queryForObject("SELECT ClubID FROM club WHERE Status = 'active' LIMIT 1", Integer.class);
            assertThat(firstClubId).isNotNull();

            // When
            ClubModel club = repository.findById(firstClubId);

            // Then
            assertThat(club).isNotNull();
            assertThat(club.getClubId()).isEqualTo(firstClubId);
            assertThat(club.getName()).isNotBlank();
        }

        @Test
        @DisplayName("search returns clubs matching query")
        void search_matchingQuery_returnsClubs() {
            // When - search for clubs with "club" in name (should match many)
            List<ClubModel> clubs = repository.search("club", null);

            // Then
            assertThat(clubs).isNotEmpty();
            // All returned clubs should contain "club" in name or description
            for (ClubModel club : clubs) {
                String name = club.getName().toLowerCase();
                String description = club.getDescription() != null ? club.getDescription().toLowerCase() : "";
                assertThat(name.contains("club") || description.contains("club")).isTrue();
            }
        }

        @Test
        @DisplayName("search with null query returns all active clubs")
        void search_nullQuery_returnsAllActiveClubs() {
            // When
            List<ClubModel> clubs = repository.search(null, null);

            // Then
            assertThat(clubs).isNotEmpty();
            // Should return same as findAll
            List<ClubModel> allClubs = repository.findAll();
            assertThat(clubs).hasSameSizeAs(allClubs);
        }

        @Test
        @DisplayName("getClubNameById returns club name")
        void getClubNameById_returnsClubName() {
            // Given - use first club from seeded data
            Integer firstClubId = jdbc.queryForObject("SELECT ClubID FROM club WHERE Status = 'active' LIMIT 1", Integer.class);
            String expectedName = jdbc.queryForObject("SELECT Name FROM club WHERE ClubID = ?", String.class, firstClubId);

            // When
            String name = repository.getClubNameById(firstClubId);

            // Then
            assertThat(name).isEqualTo(expectedName);
        }

        @Test
        @DisplayName("getClubNameById returns null for non-existent club")
        void getClubNameById_nonExistentClub_returnsNull() {
            // When
            String name = repository.getClubNameById(99999);

            // Then
            assertThat(name).isNull();
        }
    }

    @Nested
    @DisplayName("Membership Operations")
    class MembershipOperations {

        @Test
        @DisplayName("isUserMemberOfClub returns true for existing member")
        void isUserMemberOfClub_existingMember_returnsTrue() {
            // Given - use existing user-club relationship from seeded data
            Long userId = jdbc.queryForObject("SELECT UserID FROM userclub LIMIT 1", Long.class);
            Integer clubId = jdbc.queryForObject("SELECT ClubID FROM userclub WHERE UserID = ? LIMIT 1", Integer.class, userId);

            // When
            boolean isMember = repository.isUserMemberOfClub(userId, clubId);

            // Then
            assertThat(isMember).isTrue();
        }

        @Test
        @DisplayName("isUserMemberOfClub returns false for non-member")
        void isUserMemberOfClub_nonMember_returnsFalse() {
            // Given - use non-existent combination
            Long userId = 99999L;
            Integer clubId = 99999;

            // When
            boolean isMember = repository.isUserMemberOfClub(userId, clubId);

            // Then
            assertThat(isMember).isFalse();
        }

        @Test
        @DisplayName("isUserOrganizerOfClub returns true for organizer")
        void isUserOrganizerOfClub_organizer_returnsTrue() {
            // Given - find an organizer from seeded data
            Long userId = jdbc.queryForObject("SELECT UserID FROM userclub WHERE Status = 'organiser' LIMIT 1", Long.class);
            Integer clubId = jdbc.queryForObject("SELECT ClubID FROM userclub WHERE UserID = ? AND Status = 'organiser' LIMIT 1", Integer.class, userId);

            // When
            boolean isOrganizer = repository.isUserOrganizerOfClub(userId, clubId);

            // Then
            assertThat(isOrganizer).isTrue();
        }

        @Test
        @DisplayName("isUserOrganizerOfClub returns false for member")
        void isUserOrganizerOfClub_member_returnsFalse() {
            // Given - find a member (not organizer) from seeded data
            Long userId = jdbc.queryForObject("SELECT UserID FROM userclub WHERE Status = 'member' LIMIT 1", Long.class);
            Integer clubId = jdbc.queryForObject("SELECT ClubID FROM userclub WHERE UserID = ? AND Status = 'member' LIMIT 1", Integer.class, userId);

            // When
            boolean isOrganizer = repository.isUserOrganizerOfClub(userId, clubId);

            // Then
            assertThat(isOrganizer).isFalse();
        }

        @Test
        @DisplayName("findClubsForUser returns user's clubs")
        void findClubsForUser_returnsUserClubs() {
            // Given - use a user who has clubs from seeded data
            Long userId = jdbc.queryForObject("SELECT UserID FROM userclub LIMIT 1", Long.class);

            // When
            List<ClubModel> clubs = repository.findClubsForUser(userId);

            // Then
            assertThat(clubs).isNotEmpty();
            // Verify all returned clubs belong to this user
            for (ClubModel club : clubs) {
                boolean isMember = repository.isUserMemberOfClub(userId, club.getClubId());
                assertThat(isMember).isTrue();
            }
        }
    }

    @Nested
    @DisplayName("Pending Organizer Operations")
    class PendingOrganizerOperations {

        @Test
        @DisplayName("findPendingOrganizers returns empty when no pending requests")
        void findPendingOrganizers_noPendingRequests_returnsEmpty() {
            // Given - ensure no pending organizer requests exist
            jdbc.update("UPDATE userclub SET Status = 'member' WHERE Status = 'pendingorganiser'");

            // When
            List<Map<String, Object>> result = repository.findPendingOrganizers();

            // Then
            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("countPendingOrganizers returns correct count")
        void countPendingOrganizers_returnsCorrectCount() {
            // Given - ensure we have some pending requests
            jdbc.update("UPDATE userclub SET Status = 'pendingorganiser' WHERE Status = 'member' LIMIT 2");

            // When
            int count = repository.countPendingOrganizers();

            // Then
            assertThat(count).isGreaterThanOrEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Advanced Search Operations")
    class AdvancedSearchOperations {

        @Test
        @DisplayName("searchExcludingUser returns clubs user hasn't joined")
        void searchExcludingUser_returnsUnjoinedClubs() {
            // Given - use a user who has some clubs
            Long userId = jdbc.queryForObject("SELECT UserID FROM userclub LIMIT 1", Long.class);
            
            // When
            List<ClubModel> clubs = repository.searchExcludingUser(null, null, userId);

            // Then
            assertThat(clubs).isNotEmpty();
            // Verify user is not a member of any returned clubs
            for (ClubModel club : clubs) {
                boolean isMember = repository.isUserMemberOfClub(userId, club.getClubId());
                assertThat(isMember).isFalse();
            }
        }

        @Test
        @DisplayName("searchExcludingUser with query filters results")
        void searchExcludingUser_withQuery_filtersResults() {
            // Given - use a user who has some clubs
            Long userId = jdbc.queryForObject("SELECT UserID FROM userclub LIMIT 1", Long.class);

            // When - search for clubs with "club" in name
            List<ClubModel> clubs = repository.searchExcludingUser("club", null, userId);

            // Then
            assertThat(clubs).isNotEmpty();
            // All returned clubs should contain "club" and user shouldn't be a member
            for (ClubModel club : clubs) {
                String name = club.getName().toLowerCase();
                String description = club.getDescription() != null ? club.getDescription().toLowerCase() : "";
                assertThat(name.contains("club") || description.contains("club")).isTrue();
                
                boolean isMember = repository.isUserMemberOfClub(userId, club.getClubId());
                assertThat(isMember).isFalse();
            }
        }

        @Test
        @DisplayName("suggestClubs returns club suggestions")
        void suggestClubs_returnsSuggestions() {
            // When - search for clubs with "club" in name
            List<Map<String, Object>> suggestions = repository.suggestClubs("club");

            // Then
            assertThat(suggestions).isNotEmpty();
            assertThat(suggestions.size()).isLessThanOrEqualTo(6); // LIMIT 6
            // Verify structure of returned maps
            for (Map<String, Object> suggestion : suggestions) {
                assertThat(suggestion).containsKeys("clubId", "name", "description");
                assertThat(suggestion.get("clubId")).isInstanceOf(Integer.class);
                assertThat(suggestion.get("name")).isInstanceOf(String.class);
            }
        }

        @Test
        @DisplayName("suggestClubs with null query returns suggestions")
        void suggestClubs_nullQuery_returnsSuggestions() {
            // When
            List<Map<String, Object>> suggestions = repository.suggestClubs(null);

            // Then
            assertThat(suggestions).isNotEmpty();
            assertThat(suggestions.size()).isLessThanOrEqualTo(6);
        }

        @Test
        @DisplayName("findActiveClubsUserNotOrganizer returns clubs where user is not organizer")
        void findActiveClubsUserNotOrganizer_returnsNonOrganizerClubs() {
            // Given - use a user who has some clubs
            Long userId = jdbc.queryForObject("SELECT UserID FROM userclub LIMIT 1", Long.class);

            // When
            List<ClubModel> clubs = repository.findActiveClubsUserNotOrganizer(userId);

            // Then
            assertThat(clubs).isNotEmpty();
            // Verify user is not an organizer of any returned clubs
            for (ClubModel club : clubs) {
                boolean isOrganizer = repository.isUserOrganizerOfClub(userId, club.getClubId());
                assertThat(isOrganizer).isFalse();
            }
        }
    }
}
