package au.edu.rmit.sept.webapp.user.services;

import au.edu.rmit.sept.webapp.user.models.UserModel;
import au.edu.rmit.sept.webapp.user.repositories.AdminRepository;
import au.edu.rmit.sept.webapp.user.repositories.UserClubRepository;
import au.edu.rmit.sept.webapp.user.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AdminRepository adminRepository;

    @Mock
    private UserClubRepository userClubRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private UserService userService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    // --- authenticate ---
    @Test
    void authenticate_returnsUser_whenCredentialsValid() {
        UserModel user = new UserModel();
        user.setEmail("test@example.com");
        user.setPassword("hashedPassword");

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("rawPass", "hashedPassword")).thenReturn(true);

        Optional<UserModel> result = userService.authenticate("test@example.com", "rawPass");

        assertTrue(result.isPresent());
        assertEquals("test@example.com", result.get().getEmail());
    }

    @Test
    void authenticate_returnsEmpty_whenPasswordWrong() {
        UserModel user = new UserModel();
        user.setPassword("hashedPassword");

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongPass", "hashedPassword")).thenReturn(false);

        assertTrue(userService.authenticate("test@example.com", "wrongPass").isEmpty());
    }

    @Test
    void authenticate_returnsEmpty_whenUserNotFound() {
        when(userRepository.findByEmail("notfound@example.com")).thenReturn(Optional.empty());

        assertTrue(userService.authenticate("notfound@example.com", "pass").isEmpty());
    }

    // --- isStrongPassword ---
    @Test
    void isStrongPassword_acceptsValid() {
        assertTrue(userService.isStrongPassword("ValidPass1!"));
    }

    @Test
    void isStrongPassword_rejectsInvalid() {
        assertFalse(userService.isStrongPassword("weak"));
    }

    @Test
    void isStrongPassword_rejectsNull() {
        assertFalse(userService.isStrongPassword(null));
    }

    // --- register ---
    @Test
    void register_failsWhenEmailExists() {
        when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);

        assertFalse(userService.register("Name", "taken@example.com", "ValidPass1!", "avatar.png"));
    }

    @Test
    void register_failsWhenWeakPassword() {
        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);

        assertFalse(userService.register("Name", "new@example.com", "weak", "avatar.png"));
    }

    @Test
    void register_savesWhenValid() {
        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(passwordEncoder.encode("ValidPass1!")).thenReturn("encoded");

        boolean result = userService.register("Name", "new@example.com", "ValidPass1!", "avatar.png");

        assertTrue(result);
        verify(userRepository, times(1)).save(any(UserModel.class));
    }

    // --- isAdmin ---
    @Test
    void isAdmin_returnsTrue_whenAdminExists() {
        when(adminRepository.existsByEmail("admin@example.com")).thenReturn(true);

        assertTrue(userService.isAdmin("admin@example.com"));
    }

    @Test
    void isAdmin_returnsFalse_whenNotAdmin() {
        when(adminRepository.existsByEmail("user@example.com")).thenReturn(false);

        assertFalse(userService.isAdmin("user@example.com"));
    }

    // --- isOrganizer ---
    @Test
    void isOrganizer_returnsTrue_whenOrganizer() {
        when(userClubRepository.existsByIdUserIdAndStatus(1L, "organiser")).thenReturn(true);

        assertTrue(userService.isOrganizer(1L));
    }

    @Test
    void isOrganizer_returnsFalse_whenNotOrganizer() {
        when(userClubRepository.existsByIdUserIdAndStatus(1L, "organiser")).thenReturn(false);

        assertFalse(userService.isOrganizer(1L));
    }

    // --- isUser ---
    @Test
    void isUser_returnsTrue_whenNormalUser() {
        when(userRepository.existsById(1L)).thenReturn(true);
        when(adminRepository.existsByEmail("user@example.com")).thenReturn(false);
        when(userClubRepository.existsByIdUserIdAndStatus(1L, "organiser")).thenReturn(false);

        assertTrue(userService.isUser(1L, "user@example.com"));
    }

    @Test
    void isUser_returnsFalse_whenNonExistentID() {
        when(userRepository.existsById(1L)).thenReturn(true);
        when(adminRepository.existsByEmail("user@example.com")).thenReturn(false);
        when(userClubRepository.existsByIdUserIdAndStatus(1L, "organiser")).thenReturn(false);

        assertTrue(userService.isUser(1L, "user@example.com"));
    }

    @Test
    void isUser_returnsFalse_whenAdmin() {
        when(userRepository.existsById(1L)).thenReturn(true);
        when(adminRepository.existsByEmail("admin@example.com")).thenReturn(true);

        assertFalse(userService.isUser(1L, "admin@example.com"));
    }

    @Test
    void isUser_returnsFalse_whenOrganizer() {
        when(userRepository.existsById(1L)).thenReturn(true);
        when(adminRepository.existsByEmail("org@example.com")).thenReturn(false);
        when(userClubRepository.existsByIdUserIdAndStatus(1L, "organiser")).thenReturn(true);

        assertFalse(userService.isUser(1L, "org@example.com"));
    }

    // --- saveUserPreferences ---
    @Test
    void saveUserPreferences_insertsTags() {
        userService.saveUserPreferences(1L, List.of(10L, 20L));

        verify(jdbcTemplate, times(1)).update("DELETE FROM usertag WHERE UserID = ?", 1L);
        verify(jdbcTemplate, times(1)).update("INSERT INTO usertag (UserID, TagID) VALUES (?, ?)", 1L, 10L);
        verify(jdbcTemplate, times(1)).update("INSERT INTO usertag (UserID, TagID) VALUES (?, ?)", 1L, 20L);
    }

    @Test
    void saveUserPreferences_skipsWhenEmpty() {
        userService.saveUserPreferences(1L, List.of());

        verify(jdbcTemplate, times(1))
                .update(eq("DELETE FROM usertag WHERE UserID = ?"), eq(1L));
        verify(jdbcTemplate, never())
                .update(eq("INSERT INTO usertag (UserID, TagID) VALUES (?, ?)"), any(), any());
    }
}