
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
import java.util.Map;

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
        // Repo method checks exact 'organiser' — keep as-is to match your schema values.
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
        jdbcTemplate.update("DELETE FROM UserTag WHERE UserID = ?", userId);

        if (tagIds == null || tagIds.isEmpty()) return;

        // Insert new preferences
        String sql = "INSERT INTO UserTag (UserID, TagID) VALUES (?, ?)";
        for (Long tagId : tagIds) {
            jdbcTemplate.update(sql, userId, tagId);
        }
    }

    // ===== Helpers for organizer promotion / display =====

    /** Clubs where user is explicitly a 'member' (not already organiser). */
    public List<Map<String, Object>> findMemberClubs(Long userId) {
        String sql = """
            SELECT c.ClubID AS clubId, c.Name AS name
            FROM UserClub uc
            JOIN Club c ON c.ClubID = uc.ClubID
            WHERE uc.UserID = ? AND LOWER(uc.Status) = 'member'
            ORDER BY c.Name
        """;
        return jdbcTemplate.queryForList(sql, userId);
    }

    /** Clubs where user is an organiser — used to render "Organizer of ..." in the profile header. */
    public List<Map<String, Object>> findOrganizerClubs(Long userId) {
        String sql = """
            SELECT c.ClubID AS clubId, c.Name AS name
            FROM UserClub uc
            JOIN Club c ON c.ClubID = uc.ClubID
            WHERE uc.UserID = ? AND LOWER(uc.Status) = 'organiser'
            ORDER BY c.Name
        """;
        return jdbcTemplate.queryForList(sql, userId);
    }

    public String findClubName(Long clubId) {
        try {
            return jdbcTemplate.query(sql -> {
                var ps = sql.prepareStatement("SELECT Name FROM Club WHERE ClubID = ?");
                ps.setLong(1, clubId);
                return ps;
            }, rs -> rs.next() ? rs.getString(1) : null);
        } catch (Exception e) {
            return null;
        }
    }

    public String getMembershipStatus(Long userId, Long clubId) {
        try {
            return jdbcTemplate.query(sql -> {
                var ps = sql.prepareStatement(
                    "SELECT Status FROM UserClub WHERE UserID = ? AND ClubID = ?"
                );
                ps.setLong(1, userId);
                ps.setLong(2, clubId);
                return ps;
            }, rs -> rs.next() ? rs.getString(1) : null);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Idempotent: returns true if updated or already organiser;
     * returns false if the user is not a member of the club.
     */
    public boolean setOrganizerRole(Long userId, Long clubId) {
        String current = getMembershipStatus(userId, clubId);
        if (current == null) return false;                      // not a member
        if ("organiser".equalsIgnoreCase(current)) return true; // already organiser
        int updated = jdbcTemplate.update(
            "UPDATE UserClub SET Status = 'organiser' WHERE UserID = ? AND ClubID = ?",
            userId, clubId
        );
        return updated > 0;
    }
}