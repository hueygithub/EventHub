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

    public Optional<UserModel> authenticate(String email, String password) {
        Optional<UserModel> userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent() && passwordEncoder.matches(password, userOpt.get().getPassword())) {
            return userOpt;
        }
        return Optional.empty();
    }

    public boolean isStrongPassword(String password) {
        // At least 8 chars, one upper, one lower, one digit, one special char
        return password != null && password.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$");
    }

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

    public boolean isAdmin(String email) {
        return adminRepository.existsByEmail(email);
    }

    public boolean isOrganizer(Long userId) {
        return userClubRepository.existsByIdUserIdAndStatus(userId, "organiser");
    }

    public boolean isUser(Long userId, String email) {
        return userRepository.existsById(userId) && !isAdmin(email) && !isOrganizer(userId);
    }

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
}
