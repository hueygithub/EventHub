package au.edu.rmit.sept.webapp.user.repositories;

import au.edu.rmit.sept.webapp.user.models.AdminModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
class AdminRepositoryTest {

    @Autowired
    private AdminRepository adminRepository;

    @Test
    void findByEmail_existingEmail_returnsAdmin() {
        // Arrange
        AdminModel admin = new AdminModel();
        admin.setEmail("admin1@example.com");
        admin.setPassword("secret");
        admin.setName("Alice");
        adminRepository.save(admin);

        // Act
        Optional<AdminModel> found = adminRepository.findByEmail("admin1@example.com");

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Alice");
    }

    @Test
    void findByEmail_nonExistingEmail_returnsEmpty() {
        Optional<AdminModel> found = adminRepository.findByEmail("noone@example.com");
        assertThat(found).isEmpty();
    }

    @Test
    void existsByEmail_existingEmail_returnsTrue() {
        AdminModel admin = new AdminModel();
        admin.setEmail("admin2@example.com");
        admin.setPassword("topsecret");
        admin.setName("Bob");
        adminRepository.save(admin);

        boolean exists = adminRepository.existsByEmail("admin2@example.com");

        assertThat(exists).isTrue();
    }

    @Test
    void existsByEmail_nonExistingEmail_returnsFalse() {
        boolean exists = adminRepository.existsByEmail("ghost@example.com");
        assertThat(exists).isFalse();
    }

    @Test
    void save_duplicateEmail_violatesUniqueConstraint() {
        AdminModel a1 = new AdminModel();
        a1.setEmail("dupe@example.com");
        a1.setPassword("pw");
        a1.setName("First");
        adminRepository.saveAndFlush(a1);

        AdminModel a2 = new AdminModel();
        a2.setEmail("dupe@example.com");
        a2.setPassword("pw2");
        a2.setName("Second");

        assertThatThrownBy(() -> adminRepository.saveAndFlush(a2))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }
}
