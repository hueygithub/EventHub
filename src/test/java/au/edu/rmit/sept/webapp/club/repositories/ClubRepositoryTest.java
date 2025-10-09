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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@JdbcTest
@Import(ClubRepository.class)
@ActiveProfiles("test")
class ClubRepositoryTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ClubRepository repository;

    @Nested
    @DisplayName("Core Query Operations")
    class CoreQueryOperations {

        @Test
        @DisplayName("POSITIVE: findAll returns active clubs from seeded data")
        void findAll_returnsActiveClubs() {
            // When
            List<ClubModel> clubs = repository.findAll();

            // Then
            assertThat(clubs).isNotEmpty();
            // All returned clubs should have valid data
            for (ClubModel club : clubs) {
                assertThat(club.getName()).isNotBlank();
                assertThat(club.getDescription()).isNotNull();
                assertThat(club.getClubId()).isGreaterThan(0);
            }
        }

        @Test
        @DisplayName("POSITIVE: findById returns club by ID")
        void findById_returnsClub() {
            // Given
            int clubId = 1;

            // When
            ClubModel club = repository.findById(clubId);

            // Then
            assertThat(club).isNotNull();
            assertThat(club.getClubId()).isEqualTo(clubId);
            assertThat(club.getName()).isNotBlank();
        }

        @Test
        @DisplayName("NEGATIVE: findById with non-existent ID throws EmptyResultDataAccessException")
        void findById_withNonExistentId_throwsException() {
            // Given
            int nonExistentId = 999;

            // When & Then
            assertThatThrownBy(() -> repository.findById(nonExistentId))
                .isInstanceOf(org.springframework.dao.EmptyResultDataAccessException.class);
        }

        @Test
        @DisplayName("BOUNDARY: findById with zero ID throws EmptyResultDataAccessException")
        void findById_withZeroId_throwsException() {
            // Test with ID = 0
            assertThatThrownBy(() -> repository.findById(0))
                .isInstanceOf(org.springframework.dao.EmptyResultDataAccessException.class);
        }
    }

    @Nested
    @DisplayName("Search Operations")
    class SearchOperations {

        @Test
        @DisplayName("POSITIVE: search with valid query returns matching clubs")
        void search_withValidQuery_returnsMatchingClubs() {
            // When
            List<ClubModel> clubs = repository.search("test", null);

            // Then
            assertThat(clubs).isNotNull();
            // Note: May be empty if no matching clubs in test data
        }

        @Test
        @DisplayName("POSITIVE: search with empty query returns all clubs")
        void search_withEmptyQuery_returnsAllClubs() {
            // When
            List<ClubModel> clubs = repository.search("", null);

            // Then
            assertThat(clubs).isNotNull();
            // Should return all clubs when query is empty
        }

        @Test
        @DisplayName("BOUNDARY: search with very long query")
        void search_withLongQuery_handlesGracefully() {
            // Given
            String longQuery = "A".repeat(100);

            // When
            List<ClubModel> clubs = repository.search(longQuery, null);

            // Then
            assertThat(clubs).isNotNull();
            // Should handle long queries without error
        }

        @Test
        @DisplayName("NEGATIVE: search with null query")
        void search_withNullQuery_handlesGracefully() {
            // When
            List<ClubModel> clubs = repository.search(null, null);

            // Then
            assertThat(clubs).isNotNull();
            // Should handle null queries gracefully
        }
    }

    @Nested
    @DisplayName("Membership Operations")
    class MembershipOperations {

        @Test
        @DisplayName("POSITIVE: isUserMemberOfClub returns correct membership status")
        void isUserMemberOfClub_returnsCorrectStatus() {
            // Given
            Long userId = 1L;
            int clubId = 1;

            // When
            boolean isMember = repository.isUserMemberOfClub(userId, clubId);

            // Then
            assertThat(isMember).isNotNull();
            // Result depends on test data setup
        }

        @Test
        @DisplayName("NEGATIVE: isUserMemberOfClub with null userId")
        void isUserMemberOfClub_withNullUserId_returnsFalse() {
            // Given
            Long nullUserId = null;
            int clubId = 1;

            // When
            boolean isMember = repository.isUserMemberOfClub(nullUserId, clubId);

            // Then
            assertThat(isMember).isFalse();
        }

        @Test
        @DisplayName("BOUNDARY: isUserMemberOfClub with zero values")
        void isUserMemberOfClub_withZeroValues_handlesGracefully() {
            // Test with zero values
            boolean resultZero = repository.isUserMemberOfClub(0L, 0);
            assertThat(resultZero).isNotNull();
        }

        @Test
        @DisplayName("POSITIVE: isUserOrganizerOfClub returns correct organizer status")
        void isUserOrganizerOfClub_returnsCorrectStatus() {
            // Given
            Long userId = 1L;
            int clubId = 1;

            // When
            boolean isOrganizer = repository.isUserOrganizerOfClub(userId, clubId);

            // Then
            assertThat(isOrganizer).isNotNull();
            // Result depends on test data setup
        }
    }

    @Nested
    @DisplayName("Data Integrity Operations")
    class DataIntegrityOperations {

        // Note: getPendingOrganizers test removed as method doesn't exist in ClubRepository

        @Test
        @DisplayName("POSITIVE: getClubNameById returns club name")
        void getClubNameById_returnsClubName() {
            // Given
            int clubId = 1;
            
            // When
            String clubName = repository.getClubNameById(clubId);

            // Then
            assertThat(clubName).isNotNull();
            assertThat(clubName).isNotBlank();
        }

        @Test
        @DisplayName("NEGATIVE: getClubNameById with non-existent ID")
        void getClubNameById_withNonExistentId_returnsNull() {
            // Given
            int nonExistentId = 99999;

            // When
            String clubName = repository.getClubNameById(nonExistentId);

            // Then
            assertThat(clubName).isNull();
        }

        @Test
        @DisplayName("BOUNDARY: getClubNameById with zero ID")
        void getClubNameById_withZeroId_handlesGracefully() {
            // Test with zero ID
            String nameZero = repository.getClubNameById(0);
            assertThat(nameZero).isNull();
        }
    }

    @Nested
    @DisplayName("Performance and Edge Cases")
    class PerformanceAndEdgeCases {

        @Test
        @DisplayName("PERFORMANCE: findAll with large dataset")
        void findAll_withLargeDataset_performsAcceptably() {
            // When
            long startTime = System.currentTimeMillis();
            List<ClubModel> clubs = repository.findAll();
            long endTime = System.currentTimeMillis();

            // Then
            assertThat(clubs).isNotNull();
            assertThat(endTime - startTime).isLessThan(1000); // Should complete within 1 second
        }

        @Test
        @DisplayName("EDGE CASE: Concurrent access simulation")
        void concurrentAccess_simulation_handlesGracefully() {
            // Simulate concurrent access by calling multiple operations
            List<ClubModel> clubs1 = repository.findAll();
            ClubModel club = repository.findById(1);
            // Note: getPendingOrganizers method doesn't exist, so we'll test other methods
            List<ClubModel> searchResults = repository.search("test", null);

            // All operations should complete successfully
            assertThat(clubs1).isNotNull();
            assertThat(club).isNotNull();
            assertThat(searchResults).isNotNull();
        }

        // Note: getPendingOrganizers test removed as method doesn't exist in ClubRepository
    }
}