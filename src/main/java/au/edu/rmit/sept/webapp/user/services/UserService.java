// src/main/java/au/edu/rmit/sept/webapp/user/services/UserService.java
package au.edu.rmit.sept.webapp.user.services;

import au.edu.rmit.sept.webapp.user.models.AdminModel;
import au.edu.rmit.sept.webapp.user.models.UserModel;
import au.edu.rmit.sept.webapp.user.repositories.AdminRepository;
import au.edu.rmit.sept.webapp.user.repositories.UserClubRepository;
import au.edu.rmit.sept.webapp.user.repositories.UserRepository;
import au.edu.rmit.sept.webapp.user.support.AvatarCatalog;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    @Autowired private UserRepository userRepository;
    @Autowired private AdminRepository adminRepository;
    @Autowired private AvatarCatalog avatarCatalog;

    // Optional: if not present, we'll fallback to JDBC
    @Autowired(required = false)
    private UserClubRepository userClubRepository;

    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    /* ===================== AUTH ===================== */

    /** Backwards-compatible: keeps your controller compiling. */
    public Optional<UserModel> authenticate(String email, String password) {
        return authenticateUser(email, password);
    }

    public Optional<UserModel> authenticateUser(String email, String rawPassword) {
        return userRepository.findByEmail(email)
                .filter(u -> matches(u.getPassword(), rawPassword));
    }

    public Optional<AdminModel> authenticateAdmin(String email, String rawPassword) {
        return adminRepository.findByEmail(email)
                .filter(a -> matches(a.getPassword(), rawPassword));
    }

    private boolean matches(String stored, String raw) {
        if (stored != null && stored.startsWith("{noop}")) {
            return stored.substring("{noop}".length()).equals(raw);
        }
        return passwordEncoder.matches(raw, stored);
    }

    /* ===================== ROLES ===================== */

    public boolean isAdmin(String email) {
        return adminRepository.existsByEmail(email);
    }

    public boolean isOrganizer(Long userId) {
        if (userClubRepository != null) {
            return userClubRepository.existsByIdUserIdAndStatus(userId, "organiser");
        }
        Integer cnt = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM userclub WHERE UserID = ? AND Status = 'organiser'",
                Integer.class, userId);
        return cnt != null && cnt > 0;
    }

    public boolean isUser(Long userId, String email) {
        return userRepository.existsById(userId) && !isAdmin(email) && !isOrganizer(userId);
    }

    /* ===================== PASSWORD & REGISTER ===================== */

    public boolean isStrongPassword(String password) {
        return password != null &&
               password.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&]).{8,}$");
    }

    public boolean register(String name, String email, String password, String imageUrl) {
        if (userRepository.existsByEmail(email)) return false;
        if (!isStrongPassword(password)) return false;
        UserModel user = new UserModel();
        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setImageURL(imageUrl);
        userRepository.save(user);
        return true;
    }

    /* ===================== PREFERENCES ===================== */

    public void saveUserPreferences(Long userId, List<Long> tagIds) {
        jdbcTemplate.update("DELETE FROM usertag WHERE UserID = ?", userId);
        if (tagIds == null || tagIds.isEmpty()) return;
        String sql = "INSERT INTO usertag (UserID, TagID) VALUES (?, ?)";
        for (Long tagId : tagIds) {
            jdbcTemplate.update(sql, userId, tagId);
        }
    }

    /* ===================== AVATARS  ===================== */
    public UserModel updateProfile(long userId, String name, String tagsCsvIgnored, String avatarWebPath) {
        UserModel user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        // name
        if (name != null && !name.isBlank()) {
            user.setName(name.trim());                 // <- matches your UserModel
        }

        // avatar (validate against preset list)
        if (avatarWebPath != null && avatarCatalog.isAllowed(avatarWebPath)) {
            user.setImageURL(avatarWebPath);           // <- matches your UserModel
        }

        // NOTE: tagsCsvIgnored intentionally not used (no tags field in UserModel).
        // If/when you share your tag storage, we’ll wire it here.

        return userRepository.save(user);
    }

}
