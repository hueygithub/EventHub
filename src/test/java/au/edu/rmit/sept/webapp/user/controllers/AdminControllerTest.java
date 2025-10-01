package au.edu.rmit.sept.webapp.user.controllers;

import au.edu.rmit.sept.webapp.club.services.ClubService;
import au.edu.rmit.sept.webapp.common.services.ReportService;
import au.edu.rmit.sept.webapp.user.repositories.UserRepository;
import au.edu.rmit.sept.webapp.user.services.UserService;
import au.edu.rmit.sept.webapp.common.services.TagService; // for NavbarModelAdvice if it gets included
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AdminController.class)
@ActiveProfiles("test")
class AdminControllerTest {

    @Autowired
    private MockMvc mvc;

    // Controller deps
    @MockBean private ClubService clubService;
    @MockBean private UserService userService;
    @MockBean private ReportService reportService;

    // To satisfy common @ControllerAdvice if it loads
    @MockBean private UserRepository userRepository;
    @MockBean private TagService tagService;

    private MockHttpSession adminSession() {
        MockHttpSession s = new MockHttpSession();
        s.setAttribute("isAdmin", true);
        s.setAttribute("email", "admin@example.com");
        return s;
    }

    private MockHttpSession emailAdminSession() {
        MockHttpSession s = new MockHttpSession();
        s.setAttribute("email", "admin@example.com");
        return s;
    }

    private MockHttpSession nonAdminSession() {
        MockHttpSession s = new MockHttpSession();
        s.setAttribute("email", "user@example.com");
        return s;
    }

    @Nested
    @DisplayName("GET /admin/club-requests")
    class ClubRequests {

        @Test
        @DisplayName("redirects to /login when not admin")
        void notAdmin_redirectsLogin() throws Exception {
            when(userService.isAdmin("user@example.com")).thenReturn(false);

            mvc.perform(get("/admin/club-requests").session(nonAdminSession()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login"));

            verify(userService).isAdmin("user@example.com");
            verifyNoMoreInteractions(userService);
        }

        @Test
        @DisplayName("renders dashboard when admin via isAdmin session flag")
        void adminViaFlag_rendersDashboard() throws Exception {
            when(clubService.getPendingOrganizers()).thenReturn(List.of());
            when(reportService.countPendingClubReports()).thenReturn(2);
            when(reportService.countPendingEventReports()).thenReturn(3);
            when(reportService.getPendingEventReports()).thenReturn(List.of());
            when(reportService.getPendingClubReports()).thenReturn(List.of());

            mvc.perform(get("/admin/club-requests").session(adminSession()))
                    .andExpect(status().isOk())
                    .andExpect(view().name("admin/dashboard"))
                    .andExpect(model().attributeExists(
                            "clubRequests",
                            "reportedClubs",
                            "reportedEvents",
                            "reportedUsers",
                            "reportedComments",
                            "clubRequestsCount",
                            "eventReports",
                            "clubReports"
                    ));

            verify(clubService, atLeastOnce()).getPendingOrganizers();
            verify(reportService).countPendingClubReports();
            verify(reportService).countPendingEventReports();
            verify(reportService).getPendingEventReports();
            verify(reportService).getPendingClubReports();
        }

        @Test
        @DisplayName("renders dashboard when admin via email fallback check")
        void adminViaEmailCheck_rendersDashboard() throws Exception {
            when(userService.isAdmin("admin@example.com")).thenReturn(true);
            when(clubService.getPendingOrganizers()).thenReturn(List.of());

            mvc.perform(get("/admin/club-requests").session(emailAdminSession()))
                    .andExpect(status().isOk())
                    .andExpect(view().name("admin/dashboard"));

            verify(userService).isAdmin("admin@example.com");
        }
    }

    @Nested
    @DisplayName("POST /admin/club-requests/approve")
    class ApproveOrganizer {

        @Test
        @DisplayName("401 when not admin")
        void notAdmin_401() throws Exception {
            when(userService.isAdmin("user@example.com")).thenReturn(false);

            mvc.perform(post("/admin/club-requests/approve")
                            .session(nonAdminSession())
                            .param("userId", "9")
                            .param("clubId", "42"))
                    .andExpect(status().isUnauthorized());

            verify(userService).isAdmin("user@example.com");
            verifyNoInteractions(clubService);
        }

        @Test
        @DisplayName("200 + HX-Refresh when admin; service invoked")
        void admin_ok_invokesService() throws Exception {
            mvc.perform(post("/admin/club-requests/approve")
                            .session(adminSession())
                            .param("userId", "9")
                            .param("clubId", "42"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("HX-Refresh", "true"));

            verify(clubService).approveOrganizer(9L, 42);
        }
    }

    @Nested
    @DisplayName("POST /admin/club-requests/reject")
    class RejectOrganizer {

        @Test
        @DisplayName("401 when not admin")
        void notAdmin_401() throws Exception {
            when(userService.isAdmin("user@example.com")).thenReturn(false);

            mvc.perform(post("/admin/club-requests/reject")
                            .session(nonAdminSession())
                            .param("userId", "11")
                            .param("clubId", "7"))
                    .andExpect(status().isUnauthorized());

            verify(userService).isAdmin("user@example.com");
            verifyNoInteractions(clubService);
        }

        @Test
        @DisplayName("200 + HX-Refresh when admin; service invoked")
        void admin_ok_invokesService() throws Exception {
            mvc.perform(post("/admin/club-requests/reject")
                            .session(adminSession())
                            .param("userId", "11")
                            .param("clubId", "7"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("HX-Refresh", "true"));

            verify(clubService).rejectOrganizer(11L, 7);
        }
    }

    @Nested
    @DisplayName("GET /admin/stats")
    class Stats {

        @Test
        @DisplayName("returns login view when not admin")
        void notAdmin_returnsLoginView() throws Exception {
            when(userService.isAdmin("user@example.com")).thenReturn(false);

            mvc.perform(get("/admin/stats").session(nonAdminSession()))
                    .andExpect(status().isOk())
                    .andExpect(view().name("user/login"));

            verify(userService).isAdmin("user@example.com");
        }

        @Test
        @DisplayName("returns stats fragment when admin")
        void admin_returnsFragment() throws Exception {
            when(clubService.getPendingOrganizers()).thenReturn(List.of());
            when(reportService.countPendingClubReports()).thenReturn(1);
            when(reportService.countPendingEventReports()).thenReturn(4);

            mvc.perform(get("/admin/stats").session(adminSession()))
                    .andExpect(status().isOk())
                    .andExpect(view().name("admin/fragments :: stats"))
                    .andExpect(model().attributeExists(
                            "reportedClubs",
                            "reportedEvents",
                            "reportedUsers",
                            "reportedComments",
                            "clubRequestsCount"
                    ));

            verify(reportService).countPendingClubReports();
            verify(reportService).countPendingEventReports();
            verify(clubService).getPendingOrganizers();
        }
    }

    @Nested
    @DisplayName("POST /admin/reports/*")
    class ReportsActions {

        @Test
        @DisplayName("event approve -> 401 when not admin")
        void approveEvent_notAdmin() throws Exception {
            when(userService.isAdmin("user@example.com")).thenReturn(false);

            mvc.perform(post("/admin/reports/event/approve")
                            .session(nonAdminSession())
                            .param("reportId", "5")
                            .param("eventId", "77"))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(reportService);
        }

        @Test
        @DisplayName("event approve -> 200 + HX-Refresh, service invoked")
        void approveEvent_admin() throws Exception {
            mvc.perform(post("/admin/reports/event/approve")
                            .session(adminSession())
                            .param("reportId", "5")
                            .param("eventId", "77"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("HX-Refresh", "true"));

            verify(reportService).approveEventReport(5, 77);
        }

        @Test
        @DisplayName("event reject -> 401 when not admin")
        void rejectEvent_notAdmin() throws Exception {
            when(userService.isAdmin("user@example.com")).thenReturn(false);

            mvc.perform(post("/admin/reports/event/reject")
                            .session(nonAdminSession())
                            .param("reportId", "6"))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(reportService);
        }

        @Test
        @DisplayName("event reject -> 200 + HX-Refresh, service invoked")
        void rejectEvent_admin() throws Exception {
            mvc.perform(post("/admin/reports/event/reject")
                            .session(adminSession())
                            .param("reportId", "6"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("HX-Refresh", "true"));

            verify(reportService).rejectEventReport(6);
        }

        @Test
        @DisplayName("club approve -> 401 when not admin")
        void approveClub_notAdmin() throws Exception {
            when(userService.isAdmin("user@example.com")).thenReturn(false);

            mvc.perform(post("/admin/reports/club/approve")
                            .session(nonAdminSession())
                            .param("reportId", "8")
                            .param("clubId", "3"))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(reportService);
        }

        @Test
        @DisplayName("club approve -> 200 + HX-Refresh, service invoked")
        void approveClub_admin() throws Exception {
            mvc.perform(post("/admin/reports/club/approve")
                            .session(adminSession())
                            .param("reportId", "8")
                            .param("clubId", "3"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("HX-Refresh", "true"));

            verify(reportService).approveClubReport(8, 3);
        }

        @Test
        @DisplayName("club reject -> 401 when not admin")
        void rejectClub_notAdmin() throws Exception {
            when(userService.isAdmin("user@example.com")).thenReturn(false);

            mvc.perform(post("/admin/reports/club/reject")
                            .session(nonAdminSession())
                            .param("reportId", "9"))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(reportService);
        }

        @Test
        @DisplayName("club reject -> 200 + HX-Refresh, service invoked")
        void rejectClub_admin() throws Exception {
            mvc.perform(post("/admin/reports/club/reject")
                            .session(adminSession())
                            .param("reportId", "9"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("HX-Refresh", "true"));

            verify(reportService).rejectClubReport(9);
        }
    }
}
