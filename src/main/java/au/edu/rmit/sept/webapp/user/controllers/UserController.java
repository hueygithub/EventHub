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

import au.edu.rmit.sept.webapp.common.repositories.TagRepository;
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
        Optional<UserModel> userOpt = userService.authenticate(email, password);
        if (userOpt.isPresent()) {
            session.setAttribute("userId", userOpt.get().getUserId());
            session.setAttribute("email", userOpt.get().getEmail());
            session.setAttribute("userName", userOpt.get().getName());
            session.setAttribute("userImage", userOpt.get().getImageURL());
            return "redirect:/";
        } else {
            model.addAttribute("error", "Invalid credentials");
            return "user/login";
        }
    }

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

    @GetMapping("/signup")
    public String signupPage(Model model) throws IOException {
        // List all images in static/images/profile-icons
        List<String> avatars = new ArrayList<>();
        Resource resource = resourceLoader.getResource("classpath:static/images/profile-icons");
        java.io.File folder = resource.getFile();
        for (java.io.File file : Objects.requireNonNull(folder.listFiles())) {
            if (file.isFile()) {
                avatars.add("/images/profile-icons/" + file.getName());
            }
        }
        model.addAttribute("avatars", avatars);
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
        model.addAttribute("avatars", model.getAttribute("avatars")); // keep avatars on error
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

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    // TEMP: show interests (preference tags) page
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
        if (userId != null && selectedTags != null) {
            userService.saveUserPreferences(userId, selectedTags);
        }
        return "redirect:/";
    }
}
