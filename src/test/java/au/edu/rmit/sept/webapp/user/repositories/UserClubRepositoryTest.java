package au.edu.rmit.sept.webapp.user.repositories;

import au.edu.rmit.sept.webapp.user.models.UserClubModel;
import au.edu.rmit.sept.webapp.user.models.UserClubModel.UserClubId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class UserClubRepositoryTest {

    @Autowired
    private UserClubRepository repo;

    @Test
    void existsByIdUserIdAndStatus_existingOrganiser_returnsTrue() {
        // UserID=1 is already an organiser in data.sql (ClubID=1)
        boolean result = repo.existsByIdUserIdAndStatus(1L, "organiser");
        assertThat(result).isTrue();
    }

    @Test
    void existsByIdUserIdAndStatus_existingMember_returnsTrue() {
        // UserID=2 is a member in data.sql
        boolean result = repo.existsByIdUserIdAndStatus(2L, "member");
        assertThat(result).isTrue();
    }

    @Test
    void existsByIdUserIdAndStatus_nonMatchingStatus_returnsFalse() {
        // UserID=2 is not an organiser
        boolean result = repo.existsByIdUserIdAndStatus(2L, "organiser");
        assertThat(result).isFalse();
    }

    @Test
    void existsByIdUserIdAndStatus_nonExistingUser_returnsFalse() {
        boolean result = repo.existsByIdUserIdAndStatus(999L, "member");
        assertThat(result).isFalse();
    }

    @Test
    void save_newUserClub_persistsSuccessfully() {
        UserClubId id = new UserClubId();
        id.setUserId(10L);
        id.setClubId(3);

        UserClubModel newMembership = new UserClubModel();
        newMembership.setId(id);
        newMembership.setStatus("member");

        repo.save(newMembership);

        boolean result = repo.existsByIdUserIdAndStatus(10L, "member");
        assertThat(result).isTrue();
    }

    // ------------ helper to insert a row ------------
    private void insertMembership(long userId, int clubId, String status) {
        UserClubId id = new UserClubId();
        id.setUserId(userId);
        id.setClubId(clubId);

        UserClubModel uc = new UserClubModel();
        uc.setId(id);
        uc.setStatus(status);

        repo.saveAndFlush(uc);
    }

    @Nested
    @DisplayName("pending organiser admin flow")
    class PendingOrganiserFlow {

        @Test
        @DisplayName("findPendingOrganizerRows returns user/club tuples for rows with Status='pendingorganiser'")
        void findPendingOrganizerRows_returnsRows() {
            // Arrange: make sure schema allows 'pendingorganiser' in CHECK
            insertMembership(2L, 1, "pendingorganiser"); // userId=2, clubId=1 exist in seed

            // Act
            List<Object[]> rows = repo.findPendingOrganizerRows();

            // Assert: each row has [userId, userName, clubId, clubName]
            assertThat(rows).isNotEmpty();
            boolean found = rows.stream().anyMatch(r ->
                    ((Number) r[0]).longValue() == 2L &&
                            r[1] instanceof String &&
                            ((Number) r[2]).intValue() == 1 &&
                            r[3] instanceof String
            );
            assertThat(found).isTrue();
        }

        @Test
        @DisplayName("updateStatus returns 1 when row exists; status actually changes")
        void updateStatus_updatesOneRow() {
            insertMembership(3L, 2, "pendingorganiser");

            int updated = repo.updateStatus(3L, 2, "organiser");
            assertThat(updated).isEqualTo(1);

            // Verify via existsBy*
            assertThat(repo.existsByIdUserIdAndStatus(3L, "organiser")).isTrue();
            assertThat(repo.existsByIdUserIdAndStatus(3L, "pendingorganiser")).isFalse();
        }

        @Test
        @DisplayName("updateStatus returns 0 when row does not exist")
        void updateStatus_nonExisting_returnsZero() {
            int updated = repo.updateStatus(999L, 999, "organiser");
            assertThat(updated).isZero();
        }
    }
}
