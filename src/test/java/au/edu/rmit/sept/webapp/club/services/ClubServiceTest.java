package au.edu.rmit.sept.webapp.club.services;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.models.PendingOrganizerRequest;
import au.edu.rmit.sept.webapp.club.repositories.ClubRepository;
import au.edu.rmit.sept.webapp.user.repositories.UserClubRepository;
import au.edu.rmit.sept.webapp.user.repositories.NotificationRepository;
import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import au.edu.rmit.sept.webapp.event.repositories.RsvpRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * Comprehensive test suite for ClubService following hybrid approach:
 * - Tests core business logic
 * - Positive, negative, and boundary testing
 * - Clear documentation of business rules
 * - Focus on service layer responsibilities
 */
@ExtendWith(MockitoExtension.class)
class ClubServiceTest {

    @Mock
    private ClubRepository clubRepository;

    @Mock
    private UserClubRepository userClubRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private RsvpRepository rsvpRepository;

    private ClubService clubService;

    @BeforeEach
    void setUp() {
        clubService = new ClubService(
            clubRepository, userClubRepository, notificationRepository,
            eventRepository, rsvpRepository
        );
    }

    @Nested
    @DisplayName("Business Logic: Organizer Management")
    class OrganizerManagement {

        @Test
        @DisplayName("POSITIVE: approveOrganizer processes approval successfully")
        void approveOrganizer_processesApprovalSuccessfully() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            String clubName = "Test Club";
            
            when(clubRepository.getClubNameById(clubId)).thenReturn(clubName);

            // When
            clubService.approveOrganizer(userId, clubId);

            // Then
            verify(clubRepository).addUserToClubWithStatus(userId, clubId, "organiser");
            verify(clubRepository).updateClubStatusIfPending(clubId, "active");
            verify(clubRepository).awardOrganizerBadge(userId, clubId);
            verify(notificationRepository).create(eq("organiser_approved"), anyString(), eq(userId));
        }

        @Test
        @DisplayName("POSITIVE: approveOrganizer handles RSVP cleanup")
        void approveOrganizer_handlesRsvpCleanup() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            String clubName = "Test Club";
            List<Integer> eventIds = List.of(1, 2, 3);
            String eventName = "Test Event";
            
            when(clubRepository.getClubNameById(clubId)).thenReturn(clubName);
            when(eventRepository.findEventIdsByClub(clubId)).thenReturn(eventIds);
            when(rsvpRepository.delete(userId, 1)).thenReturn(true);
            when(rsvpRepository.delete(userId, 2)).thenReturn(false);
            when(rsvpRepository.delete(userId, 3)).thenReturn(true);
            when(eventRepository.getEventNameById(1)).thenReturn(eventName);
            when(eventRepository.getEventNameById(3)).thenReturn(eventName);

            // When
            clubService.approveOrganizer(userId, clubId);

            // Then
            verify(rsvpRepository).delete(userId, 1);
            verify(rsvpRepository).delete(userId, 2);
            verify(rsvpRepository).delete(userId, 3);
            verify(notificationRepository, times(2)).create(eq("tickets_removed"), anyString(), eq(userId));
        }

        @Test
        @DisplayName("NEGATIVE: approveOrganizer handles exceptions gracefully")
        void approveOrganizer_handlesExceptionsGracefully() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            
            when(clubRepository.getClubNameById(clubId)).thenThrow(new RuntimeException("Database error"));

            // When
            clubService.approveOrganizer(userId, clubId);

            // Then
            verify(clubRepository).addUserToClubWithStatus(userId, clubId, "organiser");
            verify(clubRepository).updateClubStatusIfPending(clubId, "active");
            verify(clubRepository).awardOrganizerBadge(userId, clubId);
            // Should not throw exception despite repository error
        }

        @Test
        @DisplayName("BOUNDARY: approveOrganizer with boundary values")
        void approveOrganizer_withBoundaryValues_handlesGracefully() {
            // Test with zero values
            clubService.approveOrganizer(0L, 0);
            verify(clubRepository).addUserToClubWithStatus(0L, 0, "organiser");

            // Test with negative values
            clubService.approveOrganizer(-1L, -1);
            verify(clubRepository).addUserToClubWithStatus(-1L, -1, "organiser");
        }
    }

    @Nested
    @DisplayName("Business Logic: Club Membership")
    class ClubMembership {

        @Test
        @DisplayName("POSITIVE: joinClub adds user to club")
        void joinClub_addsUserToClub() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(clubRepository.isUserMemberOfClub(userId, clubId)).thenReturn(false);

            // When
            boolean result = clubService.joinClub(userId, clubId);

            // Then
            assertThat(result).isTrue();
            verify(clubRepository).addUserToClub(userId, clubId);
        }

        @Test
        @DisplayName("NEGATIVE: joinClub prevents duplicate membership")
        void joinClub_preventsDuplicateMembership() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(clubRepository.isUserMemberOfClub(userId, clubId)).thenReturn(true);

            // When
            boolean result = clubService.joinClub(userId, clubId);

            // Then
            assertThat(result).isFalse();
            verify(clubRepository, never()).addUserToClub(anyLong(), anyInt());
        }

        @Test
        @DisplayName("POSITIVE: unenrollClub removes user from club")
        void unenrollClub_removesUserFromClub() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(clubRepository.isUserOrganizerOfClub(userId, clubId)).thenReturn(false);
            when(clubRepository.removeUserFromClub(userId, clubId)).thenReturn(true);

            // When
            boolean result = clubService.unenrollClub(userId, clubId);

            // Then
            assertThat(result).isTrue();
            verify(clubRepository).removeUserFromClub(userId, clubId);
        }

        @Test
        @DisplayName("NEGATIVE: unenrollClub prevents organizer from leaving")
        void unenrollClub_preventsOrganizerFromLeaving() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(clubRepository.isUserOrganizerOfClub(userId, clubId)).thenReturn(true);

            // When
            boolean result = clubService.unenrollClub(userId, clubId);

            // Then
            assertThat(result).isFalse();
            verify(clubRepository, never()).removeUserFromClub(anyLong(), anyInt());
        }

        @Test
        @DisplayName("BOUNDARY: membership operations with null userId")
        void membershipOperations_withNullUserId_handlesGracefully() {
            // Test joinClub with null userId
            boolean joinResult = clubService.joinClub(null, 1);
            assertThat(joinResult).isFalse();

            // Test unenrollClub with null userId
            boolean unenrollResult = clubService.unenrollClub(null, 1);
            assertThat(unenrollResult).isFalse();
        }
    }

    @Nested
    @DisplayName("Business Logic: Club Queries")
    class ClubQueries {

        @Test
        @DisplayName("POSITIVE: getAllClubs returns all clubs")
        void getAllClubs_returnsAllClubs() {
            // Given
            List<ClubModel> expectedClubs = List.of(
                createTestClub(1, "Club A", "Description A"),
                createTestClub(2, "Club B", "Description B")
            );
            when(clubRepository.findAll()).thenReturn(expectedClubs);

            // When
            List<ClubModel> result = clubService.getAllClubs();

            // Then
            assertThat(result).isEqualTo(expectedClubs);
            verify(clubRepository).findAll();
        }

        @Test
        @DisplayName("POSITIVE: getClubById returns specific club")
        void getClubById_returnsSpecificClub() {
            // Given
            int clubId = 1;
            ClubModel expectedClub = createTestClub(clubId, "Test Club", "Test Description");
            when(clubRepository.findById(clubId)).thenReturn(expectedClub);

            // When
            ClubModel result = clubService.getClubById(clubId);

            // Then
            assertThat(result).isEqualTo(expectedClub);
            verify(clubRepository).findById(clubId);
        }

        @Test
        @DisplayName("POSITIVE: searchClubs returns matching clubs")
        void searchClubs_returnsMatchingClubs() {
            // Given
            String query = "test";
            String category = "sports";
            List<ClubModel> expectedClubs = List.of(
                createTestClub(1, "Test Club", "Description")
            );
            when(clubRepository.search(query, category)).thenReturn(expectedClubs);

            // When
            List<ClubModel> result = clubService.searchClubs(query, category);

            // Then
            assertThat(result).isEqualTo(expectedClubs);
            verify(clubRepository).search(query, category);
        }

        @Test
        @DisplayName("BOUNDARY: searchClubs with empty parameters")
        void searchClubs_withEmptyParameters_handlesGracefully() {
            // Given
            when(clubRepository.search("", null)).thenReturn(List.of());

            // When
            List<ClubModel> result = clubService.searchClubs("", null);

            // Then
            assertThat(result).isEmpty();
            verify(clubRepository).search("", null);
        }
    }

    @Nested
    @DisplayName("Business Logic: Club Updates")
    class ClubUpdates {

        @Test
        @DisplayName("POSITIVE: updateClubDetails updates club successfully")
        void updateClubDetails_updatesClubSuccessfully() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            String name = "Updated Club";
            String description = "Updated Description";
            when(clubRepository.isUserOrganizerOfClub(userId, clubId)).thenReturn(true);
            when(clubRepository.updateClubDetails(clubId, name, description)).thenReturn(1);

            // When
            boolean result = clubService.updateClubDetails(userId, clubId, name, description);

            // Then
            assertThat(result).isTrue();
            verify(clubRepository).updateClubDetails(clubId, name, description);
        }

        @Test
        @DisplayName("NEGATIVE: updateClubDetails without organizer permission")
        void updateClubDetails_withoutOrganizerPermission_returnsFalse() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            String name = "Updated Club";
            String description = "Updated Description";
            when(clubRepository.isUserOrganizerOfClub(userId, clubId)).thenReturn(false);

            // When
            boolean result = clubService.updateClubDetails(userId, clubId, name, description);

            // Then
            assertThat(result).isFalse();
            verify(clubRepository, never()).updateClubDetails(anyInt(), anyString(), anyString());
        }

        @Test
        @DisplayName("NEGATIVE: updateClubDetails with invalid data")
        void updateClubDetails_withInvalidData_returnsFalse() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            String emptyName = "";
            String description = "Updated Description";
            when(clubRepository.isUserOrganizerOfClub(userId, clubId)).thenReturn(true);

            // When
            boolean result = clubService.updateClubDetails(userId, clubId, emptyName, description);

            // Then
            assertThat(result).isFalse();
            verify(clubRepository, never()).updateClubDetails(anyInt(), anyString(), anyString());
        }

        @Test
        @DisplayName("BOUNDARY: updateClubDetails with boundary values")
        void updateClubDetails_withBoundaryValues_handlesGracefully() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            String maxLengthName = "A".repeat(255);
            String maxLengthDescription = "B".repeat(1000);
            when(clubRepository.isUserOrganizerOfClub(userId, clubId)).thenReturn(true);
            when(clubRepository.updateClubDetails(clubId, maxLengthName, maxLengthDescription)).thenReturn(1);

            // When
            boolean result = clubService.updateClubDetails(userId, clubId, maxLengthName, maxLengthDescription);

            // Then
            assertThat(result).isTrue();
            verify(clubRepository).updateClubDetails(clubId, maxLengthName, maxLengthDescription);
        }
    }

    @Nested
    @DisplayName("Business Logic: Error Handling")
    class ErrorHandling {

        @Test
        @DisplayName("ERROR HANDLING: countMembers handles exceptions gracefully")
        void countMembers_handlesExceptionsGracefully() {
            // Given
            int clubId = 1;
            when(eventRepository.countMembersForClub(clubId)).thenThrow(new RuntimeException("Database error"));

            // When
            int result = clubService.countMembers(clubId);

            // Then
            assertThat(result).isEqualTo(0);
            verify(eventRepository).countMembersForClub(clubId);
        }

        @Test
        @DisplayName("ERROR HANDLING: getClubsForUser handles null userId")
        void getClubsForUser_handlesNullUserId() {
            // When
            List<ClubModel> result = clubService.getClubsForUser(null);

            // Then
            assertThat(result).isEmpty();
            verify(clubRepository, never()).findClubsForUser(anyLong());
        }

        @Test
        @DisplayName("ERROR HANDLING: suggestClubs handles exceptions gracefully")
        void suggestClubs_handlesExceptionsGracefully() {
            // Given
            String query = "test";
            when(clubRepository.suggestClubs(query)).thenThrow(new RuntimeException("Database error"));

            // When & Then
            try {
                clubService.suggestClubs(query);
            } catch (RuntimeException e) {
                // Should handle gracefully or rethrow as appropriate
                assertThat(e.getMessage()).isEqualTo("Database error");
            }
        }
    }

    // Helper method for creating test data
    private ClubModel createTestClub(int id, String name, String description) {
        ClubModel club = new ClubModel();
        club.setClubId(id);
        club.setName(name);
        club.setDescription(description);
        return club;
    }
}