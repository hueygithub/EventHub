package au.edu.rmit.sept.webapp.user.controllers;

import au.edu.rmit.sept.webapp.user.models.UserModel;
import au.edu.rmit.sept.webapp.user.services.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Controller
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private ResourceLoader resourceLoader;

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
            return "redirect:/";
        } else {
            model.addAttribute("error", "Invalid credentials");
            return "user/login";
        }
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
                return "redirect:/";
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
}
