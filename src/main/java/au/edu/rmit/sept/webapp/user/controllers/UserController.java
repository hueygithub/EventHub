
/**
 * Controller for user authentication, registration, profile, and preferences.
 * Handles login, signup, logout, password reset, and user interests.
 */

/**
 * Controller for user authentication, registration, profile, and preferences.
 * Handles login, signup, logout, password reset, and user interests.
 */
package au.edu.rmit.sept.webapp.user.controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import au.edu.rmit.sept.webapp.user.repositories.TagRepository;
import au.edu.rmit.sept.webapp.user.models.UserModel;
import au.edu.rmit.sept.webapp.user.services.UserService;
import jakarta.servlet.http.HttpSession;

@Controller
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private ResourceLoader resourceLoader;

    @Autowired
    private TagRepository tagRepository;


    /**
     * Displays the login page.
     * @return The login template path
     */

    /**
     * Displays the login page.
     * @return The login template path
     */
    @GetMapping("/login")
    public String loginPage() {
        return "user/login";
    }


    /**
     * Handles user login POST request. Authenticates user and sets session attributes.
     * @param email User email
     * @param password User password
     * @param session HttpSession for storing user info
     * @param model Spring Model for passing data to the view
     * @return Redirect to home on success, or login page with error
     */

    /**
     * Handles user login POST request. Authenticates user and sets session attributes.
     * @param email User email
     * @param password User password
     * @param session HttpSession for storing user info
     * @param model Spring Model for passing data to the view
     * @return Redirect to home on success, or login page with error
     */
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



    /**
     * Displays the forgot password page.
     * @return The forgot password template path
     */

    /**
     * Displays the forgot password page.
     * @return The forgot password template path
     */
    @GetMapping("/forgot-password")
    public String forgotPasswordPage() {
        return "user/forgot-password";
    }


    /**
     * Handles forgot password POST request. (Currently always returns error.)
     * @param email User email
     * @param session HttpSession
     * @param model Spring Model for passing data to the view
     * @return Forgot password page with error
     */

    /**
     * Handles forgot password POST request. (Currently always returns error.)
     * @param email User email
     * @param session HttpSession
     * @param model Spring Model for passing data to the view
     * @return Forgot password page with error
     */
    @PostMapping("/forgot-password")
    public String forgotPassword(@RequestParam String email,
                        HttpSession session,
                        Model model) {
        model.addAttribute("email", email);
        model.addAttribute("error", "Invalid credentials");
        return "user/forgot-password";
    }


    /**
     * Displays the signup page and lists available profile avatars.
     * @param model Spring Model for passing data to the view
     * @return The signup template path
     * @throws IOException if avatar directory cannot be read
     */

    /**
     * Displays the signup page and lists available profile avatars.
     * @param model Spring Model for passing data to the view
     * @return The signup template path
     * @throws IOException if avatar directory cannot be read
     */
    @GetMapping("/signup")
    public String signupPage(Model model) throws IOException {
        addAvatarsToModel(model);
        return "user/signup";
    }

    /**
     * Helper to add avatars list to the model.
     */
    private void addAvatarsToModel(Model model) {
        try {
            List<String> avatars = new ArrayList<>();
            Resource resource = resourceLoader.getResource("classpath:static/images/profile-icons");
            java.io.File folder = resource.getFile();
            for (java.io.File file : Objects.requireNonNull(folder.listFiles())) {
                if (file.isFile()) {
                    avatars.add("/images/profile-icons/" + file.getName());
                }
            }
            model.addAttribute("avatars", avatars);
        } catch (Exception e) {
            model.addAttribute("avatars", List.of());
        }
    }


    /**
     * Handles user signup POST request. Registers user and sets session attributes.
     * @param name User's name
     * @param email User's email
     * @param password User's password
     * @param confirmPassword Confirmation of password
     * @param avatar Selected avatar (optional)
     * @param model Spring Model for passing data to the view
     * @param session HttpSession for storing user info
     * @return Redirect to preferences on success, or signup page with error
     */

    /**
     * Handles user signup POST request. Registers user and sets session attributes.
     * @param name User's name
     * @param email User's email
     * @param password User's password
     * @param confirmPassword Confirmation of password
     * @param avatar Selected avatar (optional)
     * @param model Spring Model for passing data to the view
     * @param session HttpSession for storing user info
     * @return Redirect to preferences on success, or signup page with error
     */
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
                session.setAttribute("userId", userOpt.get().getUserId());
                session.setAttribute("email", userOpt.get().getEmail());
                session.setAttribute("userName", userOpt.get().getName());
                session.setAttribute("userImage", userOpt.get().getImageURL());
                return "redirect:/preferences"; // <-- redirect to preferences
            }
            return "redirect:/login";
        } else {
            model.addAttribute("error", "Email already exists");
            return "user/signup";
        }
    }


    /**
     * Handles user logout. Invalidates the session.
     * @param session HttpSession to invalidate
     * @return Redirect to home page
     */

    /**
     * Handles user logout. Invalidates the session.
     * @param session HttpSession to invalidate
     * @return Redirect to home page
     */
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }


    /**
     * Displays the interests (preference tags) page.
     * @return The interests template path
     */
    @GetMapping("/interests")
    public String interestsPage() {
        return "user/interests";
    }


    /**
     * Displays the preferences page with all available tags.
     * @param model Spring Model for passing data to the view
     * @return The interests template path
     */
    @GetMapping("/preferences")
    public String preferencesPage(Model model) {
        model.addAttribute("tags", tagRepository.findAll());
        return "user/interests";
    }


    /**
     * Handles saving user preferences (selected tags).
     * @param selectedTags List of selected tag IDs (nullable)
     * @param session HttpSession for user identification
     * @return Redirect to home page
     */
    @PostMapping("/preferences")
    public String savePreferences(@RequestParam(value = "selectedTags", required = false) List<Long> selectedTags,
                             HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId != null) {
            userService.saveUserPreferences(userId, selectedTags);
        }
        return "redirect:/";
    }
}
