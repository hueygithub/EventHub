package au.edu.rmit.sept.webapp.user.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class UserController {

    // TEMP: just show the login page without backend logic
    @GetMapping("/user/login")
    public String loginPage() {
        return "user/login";
    }

    // TEMP: show signup page
    @GetMapping("/user/signup")
    public String signupPage() {
        return "user/signup";
    }

    // TEMP: show interests (preference tags) page
    @GetMapping("/user/interests")
    public String interestsPage() {
        return "user/interests";
    }
}
