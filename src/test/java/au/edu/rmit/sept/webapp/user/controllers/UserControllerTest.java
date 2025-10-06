package au.edu.rmit.sept.webapp.user.controllers;

import au.edu.rmit.sept.webapp.common.GlobalControllerAdvice;
import au.edu.rmit.sept.webapp.common.models.NavbarModelAdvice;
import au.edu.rmit.sept.webapp.user.models.TagModel;
import au.edu.rmit.sept.webapp.user.models.UserModel;
import au.edu.rmit.sept.webapp.user.repositories.TagRepository;
import au.edu.rmit.sept.webapp.user.services.UserService;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Focused MVC-slice tests for UserController.
 * Excludes global advices that pull in unrelated beans.
 */
@WebMvcTest(
        controllers = UserController.class,
        excludeFilters = {
                @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = GlobalControllerAdvice.class),
                @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = NavbarModelAdvice.class)
        }
)
@ActiveProfiles("test")
class UserControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private UserService userService;

    @MockBean
    private TagRepository tagRepository;

    private static TagModel tag(long id, String name) {
        TagModel t = new TagModel();
        t.setId(id);
        t.setName(name);
        return t;
    }

    // ---------- Login ----------

    @Test
    @DisplayName("GET /login -> returns login view")
    void loginPage() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/login"));
    }

    @Test
    @DisplayName("POST /login (user) -> valid credentials redirects to / and sets session")
    void login_user_success() throws Exception {
        UserModel u = new UserModel();
        u.setUserId(42L);
        u.setEmail("user@example.com");
        u.setName("User Name");
        u.setImageURL("/img.png");

        given(userService.authenticateAdmin(anyString(), anyString())).willReturn(Optional.empty());
        given(userService.authenticateUser(eq("user@example.com"), eq("s3cr3t"))).willReturn(Optional.of(u));

        mvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("email", "user@example.com")
                        .param("password", "s3cr3t"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(request().sessionAttribute("userId", 42L))
                .andExpect(request().sessionAttribute("email", "user@example.com"))
                .andExpect(request().sessionAttribute("userName", "User Name"))
                .andExpect(request().sessionAttribute("userImage", "/img.png"));
    }

    @Test
    @DisplayName("POST /login -> invalid creds stays on login with error")
    void login_invalid() throws Exception {
        given(userService.authenticateAdmin(anyString(), anyString())).willReturn(Optional.empty());
        given(userService.authenticateUser(anyString(), anyString())).willReturn(Optional.empty());

        mvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("email", "nope@example.com")
                        .param("password", "bad"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/login"))
                .andExpect(model().attributeExists("error"))
                .andExpect(model().attribute("email", "nope@example.com"));
    }

    // If you have an AdminModel, you can add an admin-happy-path test here by stubbing
    // userService.authenticateAdmin(...) to return Optional.of(mockAdmin) and asserting redirect to /admin/club-requests.

    // ---------- Forgot password ----------

    @Test
    @DisplayName("GET /forgot-password -> returns view")
    void forgotPassword_get() throws Exception {
        mvc.perform(get("/forgot-password"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/forgot-password"));
    }

    @Test
    @DisplayName("POST /forgot-password -> echoes email and shows error")
    void forgotPassword_post() throws Exception {
        mvc.perform(post("/forgot-password")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("email", "someone@example.com"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/forgot-password"))
                .andExpect(model().attribute("email", "someone@example.com"))
                .andExpect(model().attribute("error", "Invalid credentials"));
    }

    // ---------- Signup ----------

    @Test
    @DisplayName("GET /signup -> returns signup view and 'avatars' attribute (may be empty)")
    void signup_get() throws Exception {
        mvc.perform(get("/signup"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/signup"))
                .andExpect(model().attributeExists("avatars"));
    }

    @Test
    @DisplayName("POST /signup -> password mismatch shows error and stays on signup")
    void signup_passwordMismatch() throws Exception {
        mvc.perform(post("/signup")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("name", "New User")
                        .param("email", "new@example.com")
                        .param("password", "Pass123!")
                        .param("confirmPassword", "Different123!")
                        .param("avatar", "/images/profile-icons/a.png"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/signup"))
                .andExpect(model().attributeExists("error"))
                .andExpect(model().attribute("name", "New User"))
                .andExpect(model().attribute("email", "new@example.com"))
                .andExpect(model().attributeExists("avatars"));
    }

    @Test
    @DisplayName("POST /signup -> weak password shows error and stays on signup")
    void signup_weakPassword() throws Exception {
        given(userService.isStrongPassword("weak")).willReturn(false);

        mvc.perform(post("/signup")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("name", "Weak User")
                        .param("email", "weak@example.com")
                        .param("password", "weak")
                        .param("confirmPassword", "weak"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/signup"))
                .andExpect(model().attribute("error",
                        "Password must be at least 8 characters, include upper and lower case letters, a digit, and a special character."));
    }

    @Test
    @DisplayName("POST /signup -> duplicate email shows error and stays on signup")
    void signup_emailExists() throws Exception {
        given(userService.isStrongPassword("StrongPass123!")).willReturn(true);
        given(userService.register(anyString(), anyString(), anyString(), any()))
                .willReturn(false);

        mvc.perform(post("/signup")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("name", "Existing")
                        .param("email", "alya@example.com")
                        .param("password", "StrongPass123!")
                        .param("confirmPassword", "StrongPass123!")
                        .param("avatar", "/images/profile-icons/a.png"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/signup"))
                .andExpect(model().attribute("error", "Email already exists"));
    }

    @Test
    @DisplayName("POST /signup -> success redirects to /preferences and seeds session")
    void signup_success_redirectsToPreferences() throws Exception {
        given(userService.isStrongPassword("StrongPass123!")).willReturn(true);
        given(userService.register(
                eq("Brand New"),
                eq("brand@example.com"),
                eq("StrongPass123!"),
                eq("/images/profile-icons/default.png")
        )).willReturn(true);


        UserModel created = new UserModel();
        created.setUserId(77L);
        created.setEmail("brand@example.com");
        created.setName("Brand New");
        created.setImageURL("/images/profile-icons/a.png");

        given(userService.authenticate("brand@example.com", "StrongPass123!"))
                .willReturn(Optional.of(created));

        mvc.perform(post("/signup")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("name", "Brand New")
                        .param("email", "brand@example.com")
                        .param("password", "StrongPass123!")
                        .param("confirmPassword", "StrongPass123!")
                        .param("avatar", "/images/profile-icons/a.png"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/preferences"))
                .andExpect(request().sessionAttribute("userId", 77L))
                .andExpect(request().sessionAttribute("email", "brand@example.com"))
                .andExpect(request().sessionAttribute("userName", "Brand New"))
                .andExpect(request().sessionAttribute("userImage", "/images/profile-icons/a.png"));
    }

    @Test
    @DisplayName("POST /signup -> success but authenticate fails -> redirect to /login")
    void signup_success_authenticateMissing_redirectsLogin() throws Exception {
        given(userService.isStrongPassword("StrongPass123!")).willReturn(true);
        given(userService.register(anyString(), anyString(), anyString(), any()))
                .willReturn(true);
        given(userService.authenticate(anyString(), anyString()))
                .willReturn(Optional.empty());

        mvc.perform(post("/signup")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("name", "Someone")
                        .param("email", "someone@example.com")
                        .param("password", "StrongPass123!")
                        .param("confirmPassword", "StrongPass123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    // ---------- Logout ----------

    @Test
    @DisplayName("GET /logout -> invalidates session and redirects home")
    void logout_redirectsHome() throws Exception {
        mvc.perform(get("/logout"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    // ---------- Interests / Preferences ----------

    @Test
    @DisplayName("GET /interests -> returns interests view")
    void interests_get() throws Exception {
        mvc.perform(get("/interests"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/interests"));
    }

    @Test
    void preferences_get() throws Exception {
        when(tagRepository.findAll()).thenReturn(List.of(
                tag(1L, "Music"),
                tag(2L, "Tech"),
                tag(3L, "Film")
        ));

        mvc.perform(get("/preferences"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/interests"))
                .andExpect(model().attributeExists("tags"));
    }

    @Nested
    @DisplayName("POST /preferences")
    class SavePreferences {

        @Test
        @DisplayName("with userId in session -> forwards tags to service and redirects home")
        void withUser_callsService() throws Exception {
            // We can't set session attributes with request().sessionAttribute matcher,
            // so use .sessionAttr on the request.
            mvc.perform(post("/preferences")
                            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                            .sessionAttr("userId", 1L)
                            .param("selectedTags", "1", "2", "3"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/"));

            verify(userService).saveUserPreferences(
                    eq(1L),
                    eq(List.of(1L, 2L, 3L))
            );
        }

        @Test
        @DisplayName("without userId -> does not call service, redirects home")
        void withoutUser_skipsService() throws Exception {
            mvc.perform(post("/preferences")
                            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                            .param("selectedTags", "5", "6"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/"));

            verify(userService, never()).saveUserPreferences(anyLong(), anyList());
        }
    }
}
