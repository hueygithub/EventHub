package au.edu.rmit.sept.webapp.user.repositories;

import au.edu.rmit.sept.webapp.user.models.UserModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("findByEmail returns user when email exists")
    void findByEmail_existingEmail_returnsUser() {
        // Arrange: a user is already seeded in data.sql (e.g. alya@example.com)
        Optional<UserModel> result = userRepository.findByEmail("alya@example.com");

        // Assert
        assertThat(result).isPresent();
        assertThat(result.get().getEmail()).isEqualTo("alya@example.com");
    }

    @Test
    @DisplayName("findByEmail returns empty when email does not exist")
    void findByEmail_nonExistingEmail_returnsEmpty() {
        Optional<UserModel> result = userRepository.findByEmail("notfound@example.com");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("existsByEmail returns true when email exists")
    void existsByEmail_existingEmail_returnsTrue() {
        boolean exists = userRepository.existsByEmail("alya@example.com");

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("existsByEmail returns false when email does not exist")
    void existsByEmail_nonExistingEmail_returnsFalse() {
        boolean exists = userRepository.existsByEmail("ghost@example.com");

        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("save persists a new user and findById retrieves it")
    void save_and_findById() {
        UserModel user = new UserModel();
        user.setName("Test User");
        user.setEmail("testuser@example.com");
        user.setPassword("PlainOrHashedPass");
        user.setImageURL("/images/profile-icons/default.png");

        UserModel saved = userRepository.save(user);

        Optional<UserModel> found = userRepository.findById(saved.getUserId());
        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("testuser@example.com");
    }

    @Test
    @DisplayName("updateDisplayName updates exactly one row and persists the new name")
    void updateDisplayName_updatesRow() {
        Long id = userRepository.findByEmail("alya@example.com")
                .map(UserModel::getUserId)
                .orElseThrow();

        int changed = userRepository.updateDisplayName(id, "Alya Updated");
        assertThat(changed).isEqualTo(1);

        // Read fresh from the DB
        UserModel reloaded = userRepository.findById(id).orElseThrow();
        assertThat(reloaded.getName()).isEqualTo("Alya Updated");
    }

    @Test
    @DisplayName("updateDisplayName returns 0 when user does not exist")
    void updateDisplayName_noSuchUser_returnsZero() {
        int changed = userRepository.updateDisplayName(999_999L, "Nobody");
        assertThat(changed).isZero();
    }

    @Test
    @DisplayName("updateImageUrl updates exactly one row and persists the new URL")
    void updateImageUrl_updatesRow() {
        Long id = userRepository.findByEmail("alya@example.com")
                .map(UserModel::getUserId)
                .orElseThrow();

        String newUrl = "/images/profile-icons/new.png";
        int changed = userRepository.updateImageUrl(id, newUrl);
        assertThat(changed).isEqualTo(1);

        UserModel reloaded = userRepository.findById(id).orElseThrow();
        assertThat(reloaded.getImageURL()).isEqualTo(newUrl);
    }
}
