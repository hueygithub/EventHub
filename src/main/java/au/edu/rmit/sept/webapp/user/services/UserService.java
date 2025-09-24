
/**
 * Service layer for user-related business logic.
 * Handles authentication, registration, role checks, and user preferences.
 */
package au.edu.rmit.sept.webapp.user.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import au.edu.rmit.sept.webapp.user.models.UserModel;
import au.edu.rmit.sept.webapp.user.repositories.UserRepository;
import au.edu.rmit.sept.webapp.user.repositories.AdminRepository;
import au.edu.rmit.sept.webapp.user.repositories.UserClubRepository;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private UserClubRepository userClubRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;


    /**
     * Authenticates a user by email and password.
     * @param email User email
     * @param password User password
     * @return Optional containing UserModel if authentication succeeds, empty otherwise
     */
    public Optional<UserModel> authenticate(String email, String password) {
        Optional<UserModel> userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent() && passwordEncoder.matches(password, userOpt.get().getPassword())) {
            return userOpt;
        }
        return Optional.empty();
    }


    /**
     * Checks if a password is strong (at least 8 chars, upper, lower, digit, special char).
     * @param password Password string
     * @return true if strong, false otherwise
     */
    public boolean isStrongPassword(String password) {
        // At least 8 chars, one upper, one lower, one digit, one special char
        return password != null && password.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$");
    }


    /**
     * Registers a new user if email is unique and password is strong.
     * @param name User name
     * @param email User email
     * @param password User password
     * @param imageUrl Avatar image URL
     * @return true if registration succeeds, false otherwise
     */
    public boolean register(String name, String email, String password, String imageUrl) {
        if (userRepository.existsByEmail(email)) return false;
        if (!isStrongPassword(password)) return false;
        UserModel user = new UserModel();
        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setImageURL(imageUrl); // Save avatar path
        userRepository.save(user);
        return true;
    }


    /**
     * Checks if a user is an admin by email.
     * @param email User email
     * @return true if admin, false otherwise
     */
    public boolean isAdmin(String email) {
        return adminRepository.existsByEmail(email);
    }


    /**
     * Checks if a user is an organiser by user ID.
     * @param userId User ID
     * @return true if organiser, false otherwise
     */
    public boolean isOrganizer(Long userId) {
        return userClubRepository.existsByIdUserIdAndStatus(userId, "organiser");
    }


    /**
     * Checks if a user is a regular user (not admin or organiser).
     * @param userId User ID
     * @param email User email
     * @return true if regular user, false otherwise
     */
    public boolean isUser(Long userId, String email) {
        return userRepository.existsById(userId) && !isAdmin(email) && !isOrganizer(userId);
    }


    /**
     * Saves user preferences (tags) for a user, replacing previous preferences.
     * @param userId User ID
     * @param tagIds List of tag IDs to save
     */
    public void saveUserPreferences(Long userId, List<Long> tagIds) {
        // Remove previous preferences (optional, if you want to replace)
        jdbcTemplate.update("DELETE FROM usertag WHERE UserID = ?", userId);

        if (tagIds == null || tagIds.isEmpty()) return;

        // Insert new preferences
        String sql = "INSERT INTO usertag (UserID, TagID) VALUES (?, ?)";
        for (Long tagId : tagIds) {
            jdbcTemplate.update(sql, userId, tagId);
        }
    }
}
