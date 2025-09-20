package au.edu.rmit.sept.webapp.user.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import jakarta.servlet.http.HttpSession;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    /**
     * Helper to build a GET /profile request with session values
     */
    private MockHttpServletRequestBuilder profileRequest(Long userId, String userName, String userImage, String tab) {
        MockHttpServletRequestBuilder builder = get("/profile")
                .param("tab", tab != null ? tab : "overview")
                .sessionAttr("userId", userId)
                .sessionAttr("userName", userName)
                .sessionAttr("userImage", userImage);
        return builder;
    }

    @Test
    void whenNotLoggedIn_thenRedirectToLogin() throws Exception {
        mockMvc.perform(get("/profile"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void overviewTab_showsUserDataFromSeed() throws Exception {
        // UserID = 1 => "Alya Neem", has badges, clubs, events seeded in data.sql
        mockMvc.perform(profileRequest(
                        1L,
                        "Alya Neem",
                        "https://images.pexels.com/photos/415829/pexels-photo-415829.jpeg?auto=compress&cs=tinysrgb&w=400",
                        "overview"
                ))
                .andExpect(status().isOk())
                .andExpect(view().name("user/profile"))
                .andExpect(model().attribute("currentUserName", "Alya Neem"))
                .andExpect(model().attributeExists("userTags"))
                .andExpect(model().attributeExists("badges"))
                .andExpect(model().attributeExists("currentEvents"))
                .andExpect(model().attributeExists("pastEvents"))
                .andExpect(model().attributeExists("clubs"));
    }

    @Test
    void notificationsTab_showsEmptyNotifications() throws Exception {
        mockMvc.perform(profileRequest(
                        1L,
                        "Alya Neem",
                        "https://images.pexels.com/photos/415829/pexels-photo-415829.jpeg?auto=compress&cs=tinysrgb&w=400",
                        "notifications"
                ))
                .andExpect(status().isOk())
                .andExpect(view().name("user/profile"))
                .andExpect(model().attributeExists("notifications"));
    }
}
