package au.edu.rmit.sept.webapp.user.controllers;

import au.edu.rmit.sept.webapp.user.repositories.UserRepository;
import au.edu.rmit.sept.webapp.user.services.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    // --- Login ---

    @Test
    void loginPageLoads() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/login"));
    }

    @Test
    void loginWithValidUser_redirectsToHome() throws Exception {
        mockMvc.perform(post("/login")
                        .param("email", "alya@example.com")
                        .param("password", "demoHashA"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void loginWithInvalidUser_staysOnLoginPage() throws Exception {
        mockMvc.perform(post("/login")
                        .param("email", "notareal@example.com")
                        .param("password", "wrongpass"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/login"))
                .andExpect(model().attributeExists("error"));
    }

    // --- Forgot password ---

    @Test
    void forgotPasswordPage_returnsView() throws Exception {
        mockMvc.perform(get("/forgot-password"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/forgot-password"));
    }

    @Test
    void forgotPasswordPost_showsError() throws Exception {
        mockMvc.perform(post("/forgot-password")
                        .param("email", "test@example.com"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/forgot-password"))
                .andExpect(model().attribute("error", "Invalid credentials"));
    }

    // --- Signup ---

    @Test
    void signupPageLoads() throws Exception {
        mockMvc.perform(get("/signup"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/signup"))
                .andExpect(model().attributeExists("avatars"));
    }

    @Test
    void signupWithMismatchedPasswords_returnsError() throws Exception {
        mockMvc.perform(post("/signup")
                        .param("name", "New User")
                        .param("email", "newuser@example.com")
                        .param("password", "Password123!")
                        .param("confirmPassword", "Different123!")
                        .param("avatar", "/images/profile-icons/test.png"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/signup"))
                .andExpect(model().attributeExists("error"));
    }

    @Test
    void signupFails_whenPasswordWeak() throws Exception {
        mockMvc.perform(post("/signup")
                        .param("name", "Weak User")
                        .param("email", "weak@example.com")
                        .param("password", "weakpass")
                        .param("confirmPassword", "weakpass")
                        .param("avatar", "avatar.png"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/signup"))
                .andExpect(model().attribute("error",
                        "Password must be at least 8 characters, include upper and lower case letters, a digit, and a special character."));
    }

    @Test
    void signupFails_whenEmailExists() throws Exception {
        // alya@example.com is seeded already
        mockMvc.perform(post("/signup")
                        .param("name", "Existing User")
                        .param("email", "alya@example.com")
                        .param("password", "ValidPass123!")
                        .param("confirmPassword", "ValidPass123!")
                        .param("avatar", "avatar.png"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/signup"))
                .andExpect(model().attribute("error", "Email already exists"));
    }

    @Test
    void signupSucceeds_redirectsToPreferences() throws Exception {
        mockMvc.perform(post("/signup")
                        .param("name", "Brand New User")
                        .param("email", "brandnew@example.com")
                        .param("password", "StrongPass123!")
                        .param("confirmPassword", "StrongPass123!")
                        .param("avatar", "avatar.png"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/preferences"));
    }

    // --- Logout ---

    @Test
    void logoutRedirectsToHome() throws Exception {
        mockMvc.perform(get("/logout"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    // --- Preferences ---

    @Test
    void preferencesPageLoadsWithTags() throws Exception {
        mockMvc.perform(get("/preferences"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/interests"))
                .andExpect(model().attributeExists("tags"));
    }

    @Test
    void savePreferences_withUserIdAndTags_redirectsHome() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", 1L); // seeded user ID

        mockMvc.perform(post("/preferences")
                        .session(session)
                        .param("selectedTags", "1", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void savePreferences_withoutUserIdStillRedirectsHome() throws Exception {
        mockMvc.perform(post("/preferences")
                        .param("selectedTags", "1", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }
}
