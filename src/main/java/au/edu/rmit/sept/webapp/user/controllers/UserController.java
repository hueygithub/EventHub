/**
 * Controller for user authentication, registration, profile, and preferences.
 * Handles login, signup, logout, password reset, and user interests.
 */
package au.edu.rmit.sept.webapp.user.controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import au.edu.rmit.sept.webapp.user.models.UserModel;
import au.edu.rmit.sept.webapp.user.repositories.TagRepository;
import au.edu.rmit.sept.webapp.user.services.UserService;
import jakarta.servlet.http.HttpSession;

@Controller
public class UserController {

    private static final String AVATAR_CLASSPATH_DIR = "classpath:/static/images/profile-icons/";
    private static final String AVATAR_URL_PREFIX    = "/images/profile-icons/";

    @Autowired
    private UserService userService;

    @Autowired
    private TagRepository tagRepository;

    // -------------------- Login --------------------

    @GetMapping("/login")
    public String loginPage() {
        return "user/login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String email,
                        @RequestParam String password,
                        HttpSession session,
                        Model model) {
        model.addAttribute("email", email);

        // Admin login
        var adminOpt = userService.authenticateAdmin(email, password);
        if (adminOpt.isPresent()) {
            var admin = adminOpt.get();
            session.setAttribute("adminId", admin.getAdminId());
            session.setAttribute("email", admin.getEmail());
            session.setAttribute("userName", admin.getName());
            session.setAttribute("isAdmin", true);
            return "redirect:/admin/club-requests";
        }

        // Normal user login
        var userOpt = userService.authenticateUser(email, password);
        if (userOpt.isPresent()) {
            var user = userOpt.get();
            session.setAttribute("userId", user.getUserId());
            session.setAttribute("email", user.getEmail());
            session.setAttribute("userName", user.getName());
            session.setAttribute("userImage", user.getImageURL());
            session.removeAttribute("isAdmin");
            return "redirect:/";
        }

        model.addAttribute("error", "Invalid credentials");
        return "user/login";
    }

    // -------------------- Forgot password --------------------

    @GetMapping("/forgot-password")
    public String forgotPasswordPage() {
        return "user/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgotPassword(@RequestParam String email,
                                 HttpSession session,
                                 Model model) {
        model.addAttribute("email", email);
        model.addAttribute("error", "Invalid credentials");
        return "user/forgot-password";
    }

    // -------------------- Signup --------------------

    @GetMapping("/signup")
    public String signupPage(Model model) throws IOException {
        addAvatarsToModel(model);
        return "user/signup";
    }

    @PostMapping("/signup")
    public String signup(@RequestParam String name,
                         @RequestParam String email,
                         @RequestParam String password,
                         @RequestParam String confirmPassword,
                         @RequestParam(value = "avatar", required = false) String avatar,
                         Model model,
                         HttpSession session) {

        model.addAttribute("name", name);
        model.addAttribute("email", email);

        // Validate avatar against allow-list (prevents arbitrary paths)
        var allowed = allowedAvatarUrls();
        if (avatar == null || !allowed.contains(avatar)) {
            avatar = null; // service can set a default
        }

        addAvatarsToModel(model);

        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "Passwords do not match");
            return "user/signup";
        }
        if (!userService.isStrongPassword(password)) {
            model.addAttribute("error", "Password must be at least 8 characters, include upper and lower case letters, a digit, and a special character.");
            return "user/signup";
        }

        boolean success = userService.register(name, email, password, avatar);
        if (success) {
            Optional<UserModel> userOpt = userService.authenticate(email, password);
            if (userOpt.isPresent()) {
                var u = userOpt.get();
                session.setAttribute("userId",    u.getUserId());
                session.setAttribute("email",     u.getEmail());
                session.setAttribute("userName",  u.getName());
                session.setAttribute("userImage", u.getImageURL());
                return "redirect:/preferences";
            }
            return "redirect:/login";
        } else {
            model.addAttribute("error", "Email already exists");
            return "user/signup";
        }
    }

    // -------------------- Logout --------------------

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    // -------------------- Preferences / Interests --------------------

    @GetMapping("/interests")
    public String interestsPage() {
        return "user/interests";
    }

    @GetMapping("/preferences")
    public String preferencesPage(Model model) {
        model.addAttribute("tags", tagRepository.findAll());
        return "user/interests";
    }

    @PostMapping("/preferences")
    public String savePreferences(@RequestParam(value = "selectedTags", required = false) List<Long> selectedTags,
                                  HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId != null) {
            userService.saveUserPreferences(userId, selectedTags);
        }
        return "redirect:/";
    }

    // -------------------- Helpers --------------------

    /** Add avatar URLs to the model (works in fat JAR and dev). */
    private void addAvatarsToModel(Model model) {
        model.addAttribute("avatars", allowedAvatarUrls());
    }

    /** Build the allow-list of avatar URLs by scanning classpath resources. */
    private List<String> allowedAvatarUrls() {
        try {
            var resolver = new PathMatchingResourcePatternResolver(getClass().getClassLoader());
            var list = new ArrayList<String>();
            for (String glob : new String[]{"*.png","*.jpg","*.jpeg","*.svg","*.gif"}) {
                for (Resource r : resolver.getResources(AVATAR_CLASSPATH_DIR + glob)) {
                    var fn = r.getFilename();
                    if (r.isReadable() && fn != null) list.add(AVATAR_URL_PREFIX + fn);
                }
            }
            list.sort(String::compareToIgnoreCase);
            return list;
        } catch (Exception e) {
            return List.of();
        }
    }
}
