package au.edu.rmit.sept.webapp.user.repositories;

import au.edu.rmit.sept.webapp.user.models.UserClubModel;
import au.edu.rmit.sept.webapp.user.models.UserClubModel.UserClubId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class UserClubRepositoryTest {

    @Autowired
    private UserClubRepository userClubRepository;

    @Test
    void existsByIdUserIdAndStatus_existingOrganiser_returnsTrue() {
        // UserID=1 is already an organiser in data.sql (ClubID=1)
        boolean result = userClubRepository.existsByIdUserIdAndStatus(1L, "organiser");
        assertThat(result).isTrue();
    }

    @Test
    void existsByIdUserIdAndStatus_existingMember_returnsTrue() {
        // UserID=2 is a member in data.sql
        boolean result = userClubRepository.existsByIdUserIdAndStatus(2L, "member");
        assertThat(result).isTrue();
    }

    @Test
    void existsByIdUserIdAndStatus_nonMatchingStatus_returnsFalse() {
        // UserID=2 is not an organiser
        boolean result = userClubRepository.existsByIdUserIdAndStatus(2L, "organiser");
        assertThat(result).isFalse();
    }

    @Test
    void existsByIdUserIdAndStatus_nonExistingUser_returnsFalse() {
        boolean result = userClubRepository.existsByIdUserIdAndStatus(999L, "member");
        assertThat(result).isFalse();
    }

    @Test
    void save_newUserClub_persistsSuccessfully() {
        UserClubId id = new UserClubId();
        id.setUserId(10L);
        id.setClubId(3L);

        UserClubModel newMembership = new UserClubModel();
        newMembership.setId(id);
        newMembership.setStatus("member");

        userClubRepository.save(newMembership);

        boolean result = userClubRepository.existsByIdUserIdAndStatus(10L, "member");
        assertThat(result).isTrue();
    }
}
