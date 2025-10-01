package au.edu.rmit.sept.webapp.user.services;

import au.edu.rmit.sept.webapp.user.models.AdminModel;
import au.edu.rmit.sept.webapp.user.models.UserModel;
import au.edu.rmit.sept.webapp.user.repositories.AdminRepository;
import au.edu.rmit.sept.webapp.user.repositories.UserClubRepository;
import au.edu.rmit.sept.webapp.user.repositories.UserRepository;
import au.edu.rmit.sept.webapp.user.support.AvatarCatalog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(org.mockito.junit.jupiter.MockitoExtension.class)
class UserServiceTest {

    @InjectMocks
    private UserService service;

    @Mock private UserRepository userRepository;
    @Mock private AdminRepository adminRepository;
    @Mock private AvatarCatalog avatarCatalog;
    @Mock private UserClubRepository userClubRepository;   // present by default
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void resetMocks() {
        Mockito.reset(userRepository, adminRepository, avatarCatalog, userClubRepository, passwordEncoder, jdbcTemplate);
    }

    // ----------------------------- AUTH -----------------------------

    @Nested
    class AuthenticateUser {

        @Test
        @DisplayName("authenticateUser succeeds with {noop} stored password")
        void authUser_noop() {
            UserModel u = new UserModel();
            u.setEmail("aly@example.com");
            u.setPassword("{noop}pass123");

            when(userRepository.findByEmail("aly@example.com")).thenReturn(Optional.of(u));

            var result = service.authenticateUser("aly@example.com", "pass123");
            assertThat(result).isPresent();
            assertThat(result.get()).isSameAs(u);

            verify(userRepository).findByEmail("aly@example.com");
            verifyNoInteractions(passwordEncoder);
        }

        @Test
        @DisplayName("authenticateUser succeeds with encoded stored password")
        void authUser_encoded() {
            UserModel u = new UserModel();
            u.setEmail("enc@example.com");
            u.setPassword("$2a$10$hash");

            when(userRepository.findByEmail("enc@example.com")).thenReturn(Optional.of(u));
            when(passwordEncoder.matches("raw", "$2a$10$hash")).thenReturn(true);

            var result = service.authenticateUser("enc@example.com", "raw");
            assertThat(result).isPresent().containsSame(u);

            verify(passwordEncoder).matches("raw", "$2a$10$hash");
        }

        @Test
        @DisplayName("authenticateUser fails when user not found")
        void authUser_notFound() {
            when(userRepository.findByEmail("none@example.com")).thenReturn(Optional.empty());
            var result = service.authenticateUser("none@example.com", "pwd");
            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("authenticate delegates to authenticateUser (backwards compatibility)")
        void auth_delegates() {
            UserModel u = new UserModel();
            u.setEmail("x@example.com"); u.setPassword("{noop}x");
            when(userRepository.findByEmail("x@example.com")).thenReturn(Optional.of(u));

            var result = service.authenticate("x@example.com", "x");
            assertThat(result).isPresent();
        }
    }

    @Nested
    class AuthenticateAdmin {
        @Test
        @DisplayName("authenticateAdmin succeeds")
        void authAdmin_success() {
            AdminModel a = new AdminModel();
            a.setEmail("admin@example.com");
            a.setPassword("{noop}admin");
            when(adminRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(a));

            var result = service.authenticateAdmin("admin@example.com", "admin");
            assertThat(result).isPresent().containsSame(a);

            verify(adminRepository).findByEmail("admin@example.com");
            verifyNoInteractions(passwordEncoder);
        }

        @Test
        @DisplayName("authenticateAdmin fails when not found")
        void authAdmin_notFound() {
            when(adminRepository.findByEmail("no@admin")).thenReturn(Optional.empty());
            assertThat(service.authenticateAdmin("no@admin", "x")).isEmpty();
        }
    }

    // ----------------------------- ROLES -----------------------------

    @Nested
    class Roles {

        @Test
        @DisplayName("isAdmin uses AdminRepository.existsByEmail")
        void isAdmin_true() {
            when(adminRepository.existsByEmail("a@b")).thenReturn(true);
            assertThat(service.isAdmin("a@b")).isTrue();
        }

        @Test
        @DisplayName("isOrganizer uses JPA path when repository bean present")
        void isOrganizer_viaRepository() {
            when(userClubRepository.existsByIdUserIdAndStatus(5L, "organiser")).thenReturn(true);
            assertThat(service.isOrganizer(5L)).isTrue();
            verify(userClubRepository).existsByIdUserIdAndStatus(5L, "organiser");
            verifyNoInteractions(jdbcTemplate);
        }

        @Test
        @DisplayName("isOrganizer falls back to JDBC when repository bean is null")
        void isOrganizer_viaJdbcFallback() {
            // Remove the optional bean to hit the JDBC branch
            ReflectionTestUtils.setField(service, "userClubRepository", null);
            when(jdbcTemplate.queryForObject(
                    eq("SELECT COUNT(*) FROM userclub WHERE UserID = ? AND Status = 'organiser'"),
                    eq(Integer.class), eq(9L)))
                    .thenReturn(1);

            assertThat(service.isOrganizer(9L)).isTrue();
            verify(jdbcTemplate).queryForObject(anyString(), eq(Integer.class), eq(9L));
        }

        @Test
        @DisplayName("isUser returns true only when user exists and not admin and not organiser")
        void isUser_trueOnlyWhenAppropriate() {
            when(userRepository.existsById(7L)).thenReturn(true);
            when(adminRepository.existsByEmail("u@x")).thenReturn(false);
            when(userClubRepository.existsByIdUserIdAndStatus(7L, "organiser")).thenReturn(false);

            assertThat(service.isUser(7L, "u@x")).isTrue();
        }

        @Test
        @DisplayName("isUser false if user does not exist or is admin or is organiser")
        void isUser_false() {
            // not exists
            when(userRepository.existsById(1L)).thenReturn(false);
            assertThat(service.isUser(1L, "e@e")).isFalse();

            // admin
            when(userRepository.existsById(2L)).thenReturn(true);
            when(adminRepository.existsByEmail("admin@x")).thenReturn(true);
            assertThat(service.isUser(2L, "admin@x")).isFalse();

            // organiser
            when(userRepository.existsById(3L)).thenReturn(true);
            when(adminRepository.existsByEmail("n@x")).thenReturn(false);
            when(userClubRepository.existsByIdUserIdAndStatus(3L, "organiser")).thenReturn(true);
            assertThat(service.isUser(3L, "n@x")).isFalse();
        }
    }

    // ----------------------------- PASSWORD & REGISTER -----------------------------

    @Nested
    class PasswordStrength {
        @Test
        void strongPassword_rules() {
            assertThat(service.isStrongPassword("Abcdef1!")).isTrue();
            assertThat(service.isStrongPassword("weak")).isFalse();                 // too short & missing classes
            assertThat(service.isStrongPassword("abcdefgh")).isFalse();            // no upper, digit, special
            assertThat(service.isStrongPassword("ABCDEFGH")).isFalse();            // no lower, digit, special
            assertThat(service.isStrongPassword("Abcdefgh")).isFalse();            // no digit, special
            assertThat(service.isStrongPassword("Abcdefg1")).isFalse();            // no special
        }
    }

    @Nested
    class RegisterFlow {

        @Test
        @DisplayName("register returns false when email exists")
        void register_emailExists() {
            when(userRepository.existsByEmail("x@y")).thenReturn(true);
            boolean ok = service.register("N", "x@y", "Strong1!", "/img");
            assertThat(ok).isFalse();
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("register returns false when password is weak")
        void register_weakPassword() {
            when(userRepository.existsByEmail("new@y")).thenReturn(false);
            boolean ok = service.register("N", "new@y", "weak", "/img");
            assertThat(ok).isFalse();
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("register encodes password, saves user, returns true")
        void register_success() {
            when(userRepository.existsByEmail("ok@y")).thenReturn(false);
            when(passwordEncoder.encode("Strong1!")).thenReturn("ENCODED");

            boolean ok = service.register("Name", "ok@y", "Strong1!", "/avatar.png");
            assertThat(ok).isTrue();

            ArgumentCaptor<UserModel> cap = ArgumentCaptor.forClass(UserModel.class);
            verify(userRepository).save(cap.capture());
            UserModel saved = cap.getValue();
            assertThat(saved.getName()).isEqualTo("Name");
            assertThat(saved.getEmail()).isEqualTo("ok@y");
            assertThat(saved.getPassword()).isEqualTo("ENCODED");
            assertThat(saved.getImageURL()).isEqualTo("/avatar.png");
        }
    }

    // ----------------------------- PREFERENCES -----------------------------

    @Nested
    class Preferences {

        @Test
        @DisplayName("saveUserPreferences deletes existing and inserts each tag")
        void saveUserPreferences_insertsTags() {
            service.saveUserPreferences(1L, List.of(10L, 20L));

            verify(jdbcTemplate).update("DELETE FROM usertag WHERE UserID = ?", 1L);
            verify(jdbcTemplate).update("INSERT INTO usertag (UserID, TagID) VALUES (?, ?)", 1L, 10L);
            verify(jdbcTemplate).update("INSERT INTO usertag (UserID, TagID) VALUES (?, ?)", 1L, 20L);
            verifyNoMoreInteractions(jdbcTemplate);
        }

        @Test
        @DisplayName("saveUserPreferences with null/empty only deletes")
        void saveUserPreferences_nullOrEmpty_onlyDeletes() {
            service.saveUserPreferences(2L, null);
            verify(jdbcTemplate).update("DELETE FROM usertag WHERE UserID = ?", 2L);

            Mockito.reset(jdbcTemplate);
            service.saveUserPreferences(3L, List.of());
            verify(jdbcTemplate).update("DELETE FROM usertag WHERE UserID = ?", 3L);
            verifyNoMoreInteractions(jdbcTemplate);
        }
    }

    // ----------------------------- AVATAR / PROFILE -----------------------------

    @Nested
    class UpdateProfile {

        @Test
        @DisplayName("updateProfile trims/sets name and updates avatar when allowed")
        void happyPath_updatesNameAndAvatar() {
            UserModel existing = new UserModel();
            existing.setUserId(42L);
            existing.setName("Old");
            existing.setImageURL("/old.png");

            when(userRepository.findById(42L)).thenReturn(Optional.of(existing));
            when(avatarCatalog.isAllowed("/avatars/a.png")).thenReturn(true);
            when(userRepository.save(any(UserModel.class))).thenAnswer(inv -> inv.getArgument(0));

            UserModel out = service.updateProfile(42L, "  New Name  ", "ignored", "/avatars/a.png");

            assertThat(out.getName()).isEqualTo("New Name");
            assertThat(out.getImageURL()).isEqualTo("/avatars/a.png");

            verify(userRepository).findById(42L);
            verify(avatarCatalog).isAllowed("/avatars/a.png");
            verify(userRepository).save(existing);
        }

        @Test
        @DisplayName("updateProfile ignores avatar when not allowed and ignores blank name")
        void ignoresInvalidAvatarAndBlankName() {
            UserModel existing = new UserModel();
            existing.setUserId(5L);
            existing.setName("KeepMe");
            existing.setImageURL("/img.png");

            when(userRepository.findById(5L)).thenReturn(Optional.of(existing));
            when(avatarCatalog.isAllowed("/bad.png")).thenReturn(false);
            when(userRepository.save(any(UserModel.class))).thenAnswer(inv -> inv.getArgument(0));

            UserModel out = service.updateProfile(5L, "   ", "ignored", "/bad.png");

            assertThat(out.getName()).isEqualTo("KeepMe");
            assertThat(out.getImageURL()).isEqualTo("/img.png");
        }

        @Test
        @DisplayName("updateProfile throws when user not found")
        void userNotFound_throws() {
            when(userRepository.findById(99L)).thenReturn(Optional.empty());
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> service.updateProfile(99L, "N", null, "/a.png"))
                    .withMessageContaining("User not found");
        }
    }
}
