package au.edu.rmit.sept.webapp.club.services;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.models.PendingOrganizerRequest;
import au.edu.rmit.sept.webapp.club.repositories.ClubRepository;
import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import au.edu.rmit.sept.webapp.event.repositories.RsvpRepository;
import au.edu.rmit.sept.webapp.user.repositories.NotificationRepository;
import au.edu.rmit.sept.webapp.user.repositories.UserClubRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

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

    @InjectMocks
    private ClubService service;

    @Nested
    @DisplayName("Pending Organizer Management")
    class PendingOrganizerManagement {

        @Test
        @DisplayName("getPendingOrganizers returns mapped DTOs from repository")
        void getPendingOrganizers_returnsMappedDTOs() {
            // Given
            Object[] row1 = {1L, "Alice", 10, "Tech Club"};
            Object[] row2 = {2L, "Bob", 20, "Sports Club"};
            when(userClubRepository.findPendingOrganizerRows())
                    .thenReturn(List.of(row1, row2));

            // When
            List<PendingOrganizerRequest> result = service.getPendingOrganizers();

            // Then
            assertThat(result).hasSize(2);
            assertThat(result.get(0).userId()).isEqualTo(1L);
            assertThat(result.get(0).userName()).isEqualTo("Alice");
            assertThat(result.get(0).clubId()).isEqualTo(10);
            assertThat(result.get(0).clubName()).isEqualTo("Tech Club");
            
            assertThat(result.get(1).userId()).isEqualTo(2L);
            assertThat(result.get(1).userName()).isEqualTo("Bob");
            assertThat(result.get(1).clubId()).isEqualTo(20);
            assertThat(result.get(1).clubName()).isEqualTo("Sports Club");

            verify(userClubRepository).findPendingOrganizerRows();
        }

        @Test
        @DisplayName("getPendingOrganizers returns empty list when no pending requests")
        void getPendingOrganizers_emptyWhenNoRequests() {
            when(userClubRepository.findPendingOrganizerRows()).thenReturn(List.of());

            List<PendingOrganizerRequest> result = service.getPendingOrganizers();

            assertThat(result).isEmpty();
            verify(userClubRepository).findPendingOrganizerRows();
        }

        @Test
        @DisplayName("approveOrganizer sets user as organizer and activates club")
        void approveOrganizer_setsOrganizerAndActivatesClub() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(eventRepository.findEventIdsByClub(clubId)).thenReturn(List.of(100, 200));
            when(eventRepository.getEventNameById(100)).thenReturn("Event 1");
            when(rsvpRepository.delete(userId, 100)).thenReturn(true);
            when(rsvpRepository.delete(userId, 200)).thenReturn(false);
            when(clubRepository.getClubNameById(clubId)).thenReturn("Tech Club");

            // When
            service.approveOrganizer(userId, clubId);

            // Then
            verify(clubRepository).addUserToClubWithStatus(userId, clubId, "organiser");
            verify(clubRepository).updateClubStatusIfPending(clubId, "active");
            verify(clubRepository).awardOrganizerBadge(userId, clubId);
            verify(notificationRepository).create("tickets_removed", 
                    "Your tickets for 'Event 1' were removed because you became an organizer of the club that owns this event.", userId);
            verify(notificationRepository).create("organiser_approved", 
                    "You have been approved as an organiser for 'Tech Club'.", userId);
        }

        @Test
        @DisplayName("approveOrganizer handles exceptions gracefully")
        void approveOrganizer_handlesExceptions() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(eventRepository.findEventIdsByClub(clubId)).thenThrow(new RuntimeException("DB error"));
            when(clubRepository.getClubNameById(clubId)).thenThrow(new RuntimeException("DB error"));

            // When
            service.approveOrganizer(userId, clubId);

            // Then
            verify(clubRepository).addUserToClubWithStatus(userId, clubId, "organiser");
            verify(clubRepository).updateClubStatusIfPending(clubId, "active");
            verify(clubRepository).awardOrganizerBadge(userId, clubId);
            // Should not throw exception despite DB errors
        }

        @Test
        @DisplayName("rejectOrganizer deletes pending request and creates notification")
        void rejectOrganizer_deletesPendingAndNotifies() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            ClubModel club = new ClubModel();
            club.setName("Tech Club");
            when(userClubRepository.deletePending(userId, clubId)).thenReturn(1);
            when(clubRepository.findById(clubId)).thenReturn(club);

            // When
            service.rejectOrganizer(userId, clubId);

            // Then
            verify(userClubRepository).deletePending(userId, clubId);
            verify(notificationRepository).create("organiser_rejected", 
                    "Your request to become organiser for 'Tech Club' was rejected.", userId);
            verify(clubRepository, never()).updateUserclubStatus(anyLong(), anyInt(), anyString());
        }

        @Test
        @DisplayName("rejectOrganizer falls back to member status when no pending found")
        void rejectOrganizer_fallbackToMember() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(userClubRepository.deletePending(userId, clubId)).thenReturn(0);
            ClubModel club = new ClubModel();
            club.setName("Tech Club");
            when(clubRepository.findById(clubId)).thenReturn(club);

            // When
            service.rejectOrganizer(userId, clubId);

            // Then
            verify(userClubRepository).deletePending(userId, clubId);
            verify(clubRepository).updateUserclubStatus(userId, clubId, "member");
            verify(notificationRepository).create("organiser_rejected", 
                    "Your request to become organiser for 'Tech Club' was rejected.", userId);
        }
    }

    @Nested
    @DisplayName("Club Creation & Management")
    class ClubCreationManagement {


        @Test
        @DisplayName("notifyClubSubmission creates notification with club name")
        void notifyClubSubmission_createsNotification() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(clubRepository.getClubNameById(clubId)).thenReturn("Tech Club");

            // When
            service.notifyClubSubmission(userId, clubId);

            // Then
            verify(notificationRepository).create("club_pending", 
                    "Your club 'Tech Club' is pending approval.", userId);
        }

        @Test
        @DisplayName("notifyClubSubmission handles null club name")
        void notifyClubSubmission_handlesNullClubName() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(clubRepository.getClubNameById(clubId)).thenReturn(null);

            // When
            service.notifyClubSubmission(userId, clubId);

            // Then
            verify(notificationRepository).create("club_pending", 
                    "Your club submission is pending approval.", userId);
        }
    }

    @Nested
    @DisplayName("Membership Management")
    class MembershipManagement {

        @Test
        @DisplayName("unenrollClub prevents organizers from leaving")
        void unenrollClub_preventsOrganizersFromLeaving() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(clubRepository.isUserOrganizerOfClub(userId, clubId)).thenReturn(true);

            // When
            boolean result = service.unenrollClub(userId, clubId);

            // Then
            assertThat(result).isFalse();
            verify(clubRepository).isUserOrganizerOfClub(userId, clubId);
            verify(clubRepository, never()).removeUserFromClub(anyLong(), anyInt());
        }

        @Test
        @DisplayName("unenrollClub allows members to leave")
        void unenrollClub_allowsMembersToLeave() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(clubRepository.isUserOrganizerOfClub(userId, clubId)).thenReturn(false);
            when(clubRepository.removeUserFromClub(userId, clubId)).thenReturn(true);

            // When
            boolean result = service.unenrollClub(userId, clubId);

            // Then
            assertThat(result).isTrue();
            verify(clubRepository).isUserOrganizerOfClub(userId, clubId);
            verify(clubRepository).removeUserFromClub(userId, clubId);
        }

        @Test
        @DisplayName("joinClub returns false if already member")
        void joinClub_returnsFalseIfAlreadyMember() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(clubRepository.isUserMemberOfClub(userId, clubId)).thenReturn(true);

            // When
            boolean result = service.joinClub(userId, clubId);

            // Then
            assertThat(result).isFalse();
            verify(clubRepository).isUserMemberOfClub(userId, clubId);
            verify(clubRepository, never()).addUserToClub(anyLong(), anyInt());
        }

        @Test
        @DisplayName("joinClub adds user if not already member")
        void joinClub_addsUserIfNotMember() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(clubRepository.isUserMemberOfClub(userId, clubId)).thenReturn(false);

            // When
            boolean result = service.joinClub(userId, clubId);

            // Then
            assertThat(result).isTrue();
            verify(clubRepository).isUserMemberOfClub(userId, clubId);
            verify(clubRepository).addUserToClub(userId, clubId);
        }

        @Test
        @DisplayName("countMembers returns count from repository")
        void countMembers_returnsCountFromRepository() {
            // Given
            int clubId = 10;
            when(eventRepository.countMembersForClub(clubId)).thenReturn(25);

            // When
            int result = service.countMembers(clubId);

            // Then
            assertThat(result).isEqualTo(25);
            verify(eventRepository).countMembersForClub(clubId);
        }

        @Test
        @DisplayName("countMembers returns 0 on exception")
        void countMembers_returnsZeroOnException() {
            // Given
            int clubId = 10;
            when(eventRepository.countMembersForClub(clubId)).thenThrow(new RuntimeException("DB error"));

            // When
            int result = service.countMembers(clubId);

            // Then
            assertThat(result).isEqualTo(0);
            verify(eventRepository).countMembersForClub(clubId);
        }
    }

    @Nested
    @DisplayName("Club Queries")
    class ClubQueries {

        @Test
        @DisplayName("getClubsForUser returns empty list for null userId")
        void getClubsForUser_returnsEmptyForNullUserId() {
            // When
            List<ClubModel> result = service.getClubsForUser(null);

            // Then
            assertThat(result).isEmpty();
            verifyNoInteractions(clubRepository);
        }
    }

    @Nested
    @DisplayName("Club Updates")
    class ClubUpdates {

        @Test
        @DisplayName("updateClubDetails returns false for null userId")
        void updateClubDetails_returnsFalseForNullUserId() {
            // When
            boolean result = service.updateClubDetails(null, 10, "New Name", "New Description");

            // Then
            assertThat(result).isFalse();
            verifyNoInteractions(clubRepository);
        }

        @Test
        @DisplayName("updateClubDetails returns false if user is not organizer")
        void updateClubDetails_returnsFalseIfNotOrganizer() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(clubRepository.isUserOrganizerOfClub(userId, clubId)).thenReturn(false);

            // When
            boolean result = service.updateClubDetails(userId, clubId, "New Name", "New Description");

            // Then
            assertThat(result).isFalse();
            verify(clubRepository).isUserOrganizerOfClub(userId, clubId);
            verify(clubRepository, never()).updateClubDetails(anyInt(), anyString(), anyString());
        }

        @Test
        @DisplayName("updateClubDetails returns false for empty name")
        void updateClubDetails_returnsFalseForEmptyName() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(clubRepository.isUserOrganizerOfClub(userId, clubId)).thenReturn(true);

            // When
            boolean result = service.updateClubDetails(userId, clubId, "", "Description");

            // Then
            assertThat(result).isFalse();
            verify(clubRepository).isUserOrganizerOfClub(userId, clubId);
            verify(clubRepository, never()).updateClubDetails(anyInt(), anyString(), anyString());
        }

        @Test
        @DisplayName("updateClubDetails updates successfully for organizer")
        void updateClubDetails_updatesSuccessfully() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(clubRepository.isUserOrganizerOfClub(userId, clubId)).thenReturn(true);
            when(clubRepository.updateClubDetails(clubId, "New Name", "New Description")).thenReturn(1);

            // When
            boolean result = service.updateClubDetails(userId, clubId, "New Name", "New Description");

            // Then
            assertThat(result).isTrue();
            verify(clubRepository).isUserOrganizerOfClub(userId, clubId);
            verify(clubRepository).updateClubDetails(clubId, "New Name", "New Description");
        }

        @Test
        @DisplayName("deleteClub returns false for null userId")
        void deleteClub_returnsFalseForNullUserId() {
            // When
            boolean result = service.deleteClub(null, 10);

            // Then
            assertThat(result).isFalse();
            verifyNoInteractions(clubRepository);
        }

        @Test
        @DisplayName("deleteClub returns false if user is not organizer")
        void deleteClub_returnsFalseIfNotOrganizer() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(clubRepository.isUserOrganizerOfClub(userId, clubId)).thenReturn(false);

            // When
            boolean result = service.deleteClub(userId, clubId);

            // Then
            assertThat(result).isFalse();
            verify(clubRepository).isUserOrganizerOfClub(userId, clubId);
            verify(clubRepository, never()).softDeleteClub(anyInt());
        }

        @Test
        @DisplayName("deleteClub performs soft delete and notifies members")
        void deleteClub_performsSoftDeleteAndNotifies() {
            // Given
            Long userId = 1L;
            int clubId = 10;
            when(clubRepository.isUserOrganizerOfClub(userId, clubId)).thenReturn(true);
            when(clubRepository.softDeleteClub(clubId)).thenReturn(1);
            when(clubRepository.getClubNameById(clubId)).thenReturn("Tech Club");
            when(clubRepository.listMemberIdsByClub(clubId)).thenReturn(List.of(2L, 3L));

            // When
            boolean result = service.deleteClub(userId, clubId);

            // Then
            assertThat(result).isTrue();
            verify(clubRepository).isUserOrganizerOfClub(userId, clubId);
            verify(clubRepository).softDeleteClub(clubId);
            verify(clubRepository).deleteAllMembershipsForClub(clubId);
            verify(clubRepository).removeOrganizerBadgeForClub(clubId);
            verify(notificationRepository).create("club_deleted", 
                    "The club 'Tech Club' was deleted and you were removed from it.", 2L);
            verify(notificationRepository).create("club_deleted", 
                    "The club 'Tech Club' was deleted and you were removed from it.", 3L);
        }
    }

    @Nested
    @DisplayName("Club Images")
    class ClubImages {

        @Test
        @DisplayName("setClubImage delegates to repository for valid data")
        void setClubImage_delegatesToRepository() {
            // Given
            int clubId = 10;
            byte[] data = "image data".getBytes();
            String contentType = "image/jpeg";
            String filename = "test.jpg";

            // When
            service.setClubImage(clubId, data, contentType, filename);

            // Then
            verify(clubRepository).setClubImage(clubId, data, contentType, filename);
        }
    }
}
