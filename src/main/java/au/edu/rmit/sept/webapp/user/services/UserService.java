// src/main/java/au/edu/rmit/sept/webapp/user/services/UserService.java
package au.edu.rmit.sept.webapp.user.services;

import au.edu.rmit.sept.webapp.user.models.AdminModel;
import au.edu.rmit.sept.webapp.user.models.UserModel;
import au.edu.rmit.sept.webapp.user.repositories.AdminRepository;
import au.edu.rmit.sept.webapp.user.repositories.UserClubRepository;
import au.edu.rmit.sept.webapp.user.repositories.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Optional;
import java.util.Map;

@Service
public class UserService {

    @Autowired private UserRepository userRepository;
    @Autowired private AdminRepository adminRepository;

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

<<<<<<< HEAD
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
=======
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
    public void saveUserPreferences(Long userId, List<Long> tagIds) {
        jdbcTemplate.update("DELETE FROM usertag WHERE UserID = ?", userId);
        if (tagIds == null || tagIds.isEmpty()) return;
        String sql = "INSERT INTO usertag (UserID, TagID) VALUES (?, ?)";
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