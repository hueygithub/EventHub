package au.edu.rmit.sept.webapp.user.controllers;

import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import au.edu.rmit.sept.webapp.event.services.RsvpService;
import au.edu.rmit.sept.webapp.user.repositories.BadgeRepository;
import au.edu.rmit.sept.webapp.user.repositories.NotificationRepository;
import au.edu.rmit.sept.webapp.user.repositories.TagRepository;
import au.edu.rmit.sept.webapp.user.repositories.UserRepository;
import au.edu.rmit.sept.webapp.user.support.AvatarCatalog;
import au.edu.rmit.sept.webapp.club.repositories.ClubRepository;
import au.edu.rmit.sept.webapp.common.services.TagService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import jakarta.servlet.ServletException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProfileController.class)
class ProfileControllerTest {

    @Autowired
    private MockMvc mvc;

    // Collaborators mocked for @WebMvcTest
    @MockBean private EventRepository eventRepo;
    @MockBean private BadgeRepository badgeRepo;
    @MockBean private ClubRepository clubRepo;
    @MockBean private TagRepository tagRepo;
    @MockBean private TagService tagService;
    @MockBean private RsvpService rsvpService;
    @MockBean private NotificationRepository notificationRepo;
    @MockBean private UserRepository userRepo;
    @MockBean private AvatarCatalog avatarCatalog;

    private MockHttpSession loggedInSession() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", 1L);
        session.setAttribute("userName", "Alya");
        session.setAttribute("userImage", "/images/profile-icons/default.png");
        return session;
    }

    @Nested
    class ProfilePage {

        @Test
        @DisplayName("GET /profile redirects to login when no session user")
        void redirectsToLoginWhenNoUser() throws Exception {
            mvc.perform(get("/profile"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login"));
        }

        @Test
        @DisplayName("GET /profile?tab=overview renders model with overview data")
        void overviewTabRenders() throws Exception {
            MockHttpSession sess = loggedInSession();

            when(avatarCatalog.all()).thenReturn(List.of("/a.png", "/b.png")); // @ModelAttribute
            when(tagRepo.findAll()).thenReturn(List.of()); // just to avoid NPE
            when(tagRepo.findNamesByUserId(1L)).thenReturn(List.of("Tech", "Film"));
            when(notificationRepo.countByUser(1L)).thenReturn(3);

            // Upcoming events + RSVP check
            EventModel e1 = new EventModel(); e1.setEventId(10);
            EventModel e2 = new EventModel(); e2.setEventId(11);
            when(eventRepo.findUpcomingForUser(1L)).thenReturn(List.of(e1, e2));
            when(rsvpService.findEventIdsByUser(1L)).thenReturn(List.of(10)); // only e1 is RSVPed

            when(eventRepo.findPastForUser(1L)).thenReturn(List.of());
            when(badgeRepo.findByUserId(1L)).thenReturn(List.of());
            when(clubRepo.findClubsForUser(1L)).thenReturn(List.of());

            mvc.perform(get("/profile").param("tab", "overview").session(sess))
                    .andExpect(status().isOk())
                    .andExpect(view().name("user/profile"))
                    .andExpect(model().attribute("tab", "overview"))
                    .andExpect(model().attributeExists("currentUserName", "currentUserImage"))
                    .andExpect(model().attributeExists("userTags", "notificationCount", "avatars"))
                    .andExpect(model().attributeExists("currentEvents", "pastEvents", "clubs"))
                    .andExpect(model().attribute("currentEvents", hasSize(2)));

            // Verify RSVPed flag logic was exercised: e1 true, e2 false
            // (We can’t assert deep object state via matchers easily; sanity-check via direct object)
            assert e1.getUserRsvped() != null && e1.getUserRsvped();
            assert e2.getUserRsvped() != null && !e2.getUserRsvped();
        }

        @Test
        @DisplayName("GET /profile?tab=notifications renders notifications list")
        void notificationsTabRenders() throws Exception {
            MockHttpSession sess = loggedInSession();
            when(avatarCatalog.all()).thenReturn(List.of("/a.png")); // ensure @ModelAttribute not null
            when(notificationRepo.countByUser(1L)).thenReturn(0);

            // listByUser is allowed to return null; controller converts to empty list
            when(notificationRepo.listByUser(1L)).thenReturn(null);

            mvc.perform(get("/profile").param("tab", "notifications").session(sess))
                    .andExpect(status().isOk())
                    .andExpect(view().name("user/profile"))
                    .andExpect(model().attribute("tab", "notifications"))
                    .andExpect(model().attributeExists("notifications"));
        }
    }

    @Nested
    class NotificationEndpoints {

        @Test
        @DisplayName("POST /profile/notifications/{id}/ack redirects to login without session")
        void ackNoSession() throws Exception {
            mvc.perform(post("/profile/notifications/5/ack"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login"));
        }

        @Test
        @DisplayName("POST /profile/notifications/{id}/ack -> redirect on success (non-HTMX)")
        void ackSuccessRedirect() throws Exception {
            MockHttpSession sess = loggedInSession();
            when(notificationRepo.acknowledge(1L, 5)).thenReturn(1);

            mvc.perform(post("/profile/notifications/5/ack").session(sess))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/profile?tab=notifications"));
        }

        @Test
        @DisplayName("POST /profile/notifications/{id}/ack -> 204 + HX headers on success (HTMX)")
        void ackSuccessHtmx() throws Exception {
            MockHttpSession sess = loggedInSession();
            when(notificationRepo.acknowledge(1L, 5)).thenReturn(1);

            mvc.perform(post("/profile/notifications/5/ack")
                            .session(sess)
                            .header("HX-Request", "true"))
                    .andExpect(status().isNoContent())
                    .andExpect(header().string("HX-Trigger", "notifications-updated"))
                    .andExpect(header().string("HX-Redirect", "/profile?tab=notifications"));
        }

        @Test
        @DisplayName("POST /profile/notifications/{id}/ack -> 404 + HX headers when not found (HTMX)")
        void ackNotFoundHtmx() throws Exception {
            MockHttpSession sess = loggedInSession();
            when(notificationRepo.acknowledge(1L, 99)).thenReturn(0);

            mvc.perform(post("/profile/notifications/99/ack")
                            .session(sess)
                            .header("HX-Request", "true"))
                    .andExpect(status().isNotFound())
                    .andExpect(header().string("HX-Trigger", "notifications-updated"));
        }

        @Test
        @DisplayName("GET /profile/notifications/count -> '0' when no session")
        void countNoSession() throws Exception {
            mvc.perform(get("/profile/notifications/count"))
                    .andExpect(status().isOk())
                    .andExpect(content().string("0"));
        }

        @Test
        @DisplayName("GET /profile/notifications/count -> returns repo count as string")
        void countWithSession() throws Exception {
            MockHttpSession sess = loggedInSession();
            when(notificationRepo.countByUser(1L)).thenReturn(7);

            mvc.perform(get("/profile/notifications/count").session(sess))
                    .andExpect(status().isOk())
                    .andExpect(content().string("7"));
        }

        @Test
        @DisplayName("POST /profile/notifications/{id}/delete -> redirect on success (non-HTMX)")
        void deleteSuccessRedirect() throws Exception {
            MockHttpSession sess = loggedInSession();
            when(notificationRepo.delete(1L, 5)).thenReturn(1);

            mvc.perform(post("/profile/notifications/5/delete").session(sess))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/profile?tab=notifications"));
        }

        @Test
        @DisplayName("POST /profile/notifications/{id}/delete -> 204 + HX headers on success (HTMX)")
        void deleteSuccessHtmx() throws Exception {
            MockHttpSession sess = loggedInSession();
            when(notificationRepo.delete(1L, 5)).thenReturn(1);

            mvc.perform(post("/profile/notifications/5/delete")
                            .session(sess)
                            .header("HX-Request", "true"))
                    .andExpect(status().isNoContent())
                    .andExpect(header().string("HX-Trigger", "notifications-updated"))
                    .andExpect(header().string("HX-Redirect", "/profile?tab=notifications"));
        }

        @Test
        @DisplayName("POST /profile/notifications/{id}/delete -> 404 + HX headers when not found (HTMX)")
        void deleteNotFoundHtmx() throws Exception {
            MockHttpSession sess = loggedInSession();
            when(notificationRepo.delete(1L, 999)).thenReturn(0);

            mvc.perform(post("/profile/notifications/999/delete")
                            .session(sess)
                            .header("HX-Request", "true"))
                    .andExpect(status().isNotFound())
                    .andExpect(header().string("HX-Trigger", "notifications-updated"));
        }
    }

    @Nested
    class UpdateProfile {

        @Test
        @DisplayName("POST /profile/update -> happy path updates name, avatar, and tags; returns fragment")
        void updateProfileHappyPath() throws Exception {
            MockHttpSession sess = loggedInSession();

            when(avatarCatalog.isAllowed("/avatars/a.png")).thenReturn(true);
            // returned value isn't asserted directly, but controller calls this to rehydrate the fragment
            when(tagRepo.findNamesByUserId(1L)).thenReturn(List.of("Tech", "Film"));
            // avoid null in model for 'allClubs'
            when(clubRepo.findActiveClubsUserNotOrganizer(1L)).thenReturn(List.of());

            mvc.perform(post("/profile/update")
                            .session(sess)
                            .param("name", "  New Name  ")
                            .param("tags", "Tech, Film , ,")   // -> should become ["Tech","Film"]
                            .param("avatar", "/avatars/a.png"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("user/profile :: coverCard"))
                    .andExpect(model().attribute("currentUserName", "New Name"))
                    .andExpect(model().attribute("currentUserImage", "/avatars/a.png"))
                    .andExpect(model().attributeExists("userTags", "allClubs"));

            // name + avatar updated
            verify(userRepo).updateDisplayName(1L, "New Name");
            verify(userRepo).updateImageUrl(1L, "/avatars/a.png");

            // tags replaced: delete all, then insert the cleaned list
            verify(tagRepo).deleteAllByUserId(1L);
            verify(tagRepo).insertAll(eq(1L), argThat(tags -> {
                if (tags == null) return false;
                var lowered = tags.stream()
                        .map(String::trim)
                        .map(String::toLowerCase)
                        .collect(java.util.stream.Collectors.toSet());
                // must be exactly Tech + Film, ignoring case and order
                return lowered.equals(java.util.Set.of("tech", "film"));
            }));

            // fragment rehydration calls
            verify(tagRepo).findNamesByUserId(1L);
            verify(clubRepo).findActiveClubsUserNotOrganizer(1L);

            verifyNoMoreInteractions(tagRepo, clubRepo);
            // (intentionally not including userRepo here)
        }


        @Test
        @DisplayName("POST /profile/update -> blank name, avatar not allowed, empty tags")
        void updateProfileEdgeCases() throws Exception {
            MockHttpSession sess = loggedInSession();

            when(avatarCatalog.isAllowed("not-allowed")).thenReturn(false);
            when(tagRepo.findNamesByUserId(1L)).thenReturn(List.of());

            mvc.perform(post("/profile/update")
                            .session(sess)
                            .param("name", "   ")                 // blank => don’t update display name
                            .param("avatar", "not-allowed"))      // not allowed => don’t update image
                    .andExpect(status().isOk())
                    .andExpect(view().name("user/profile :: coverCard"))
                    .andExpect(model().attributeExists("currentUserName", "currentUserImage", "userTags", "allClubs"));

            verify(userRepo, never()).updateDisplayName(anyLong(), anyString());
            verify(userRepo, never()).updateImageUrl(anyLong(), anyString());

            verify(tagRepo).deleteAllByUserId(1L);
            verify(tagRepo, never()).insertAll(anyLong(), anyList());
        }

        @Test
        @DisplayName("POST /profile/update -> throws when no session user")
        void updateProfileNoSession_throwsServletExceptionWithCause() {
            ServletException ex = assertThrows(ServletException.class, () ->
                    mvc.perform(post("/profile/update")
                                    .param("name", "Whatever"))
                            .andReturn() // forces execution; optional, perform() already triggers it
            );

            assertThat(ex.getCause())
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("No user in session");
        }
    }
}
