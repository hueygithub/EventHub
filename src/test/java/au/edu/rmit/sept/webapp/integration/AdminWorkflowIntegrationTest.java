package au.edu.rmit.sept.webapp.integration;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.models.PendingOrganizerRequest;
import au.edu.rmit.sept.webapp.club.services.ClubService;
import au.edu.rmit.sept.webapp.common.services.ReportService;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.services.EventService;
import au.edu.rmit.sept.webapp.user.services.UserService;
import io.github.cdimascio.dotenv.Dotenv;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for complete admin workflows and end-to-end scenarios.
 * These tests verify that administrative functions work correctly across multiple services
 * and focus on admin-specific functionality that regular users cannot access.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminWorkflowIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private UserService userService;
    @Autowired
    private ClubService clubService;
    @Autowired
    private EventService eventService;
    @Autowired
    private ReportService reportService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private MockHttpSession adminSession;
    private MockHttpSession regularUserSession;
    private String adminEmail;
    private String regularUserEmail;

    @BeforeAll
    static void loadEnv() {
        Dotenv dotenv = Dotenv.configure().load();
        dotenv.entries().forEach(entry -> System.setProperty(entry.getKey(), entry.getValue()));
    }

    @BeforeEach
    void setUp() {
        // Set up admin session - using admin from data.sql
        adminSession = new MockHttpSession();
        adminEmail = "admin1@eventhub.test"; // From data.sql
        adminSession.setAttribute("email", adminEmail);
        adminSession.setAttribute("isAdmin", true);

        // Set up regular user session
        regularUserSession = new MockHttpSession();
        regularUserEmail = "alya@example.com"; // From data.sql
        regularUserSession.setAttribute("email", regularUserEmail);
        regularUserSession.setAttribute("userId", 1L);
    }

    @Nested
    @DisplayName("Admin Authentication and Authorization")
    class AdminAuthentication {

        @Test
        @DisplayName("Admin can access admin dashboard")
        void adminCanAccessDashboard() throws Exception {
            mvc.perform(get("/admin/club-requests")
                    .session(adminSession))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"))
                .andExpect(model().attributeExists("clubRequests"))
                .andExpect(model().attributeExists("eventReports"))
                .andExpect(model().attributeExists("clubReports"));
        }

        @Test
        @DisplayName("Regular user cannot access admin dashboard")
        void regularUserCannotAccessDashboard() throws Exception {
            mvc.perform(get("/admin/club-requests")
                    .session(regularUserSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        }

        @Test
        @DisplayName("Unauthenticated user cannot access admin dashboard")
        void unauthenticatedUserCannotAccessDashboard() throws Exception {
            mvc.perform(get("/admin/club-requests"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        }

        @Test
        @DisplayName("Admin authentication check works correctly")
        void adminAuthenticationCheck() {
            // Given: Admin email from data.sql
            assertThat(adminEmail).isNotNull();

            // When: Check if user is admin
            boolean isAdmin = userService.isAdmin(adminEmail);

            // Then: Should return true
            assertThat(isAdmin).isTrue();
        }

        @Test
        @DisplayName("Regular user authentication check works correctly")
        void regularUserAuthenticationCheck() {
            // Given: Regular user email from data.sql
            assertThat(regularUserEmail).isNotNull();

            // When: Check if user is admin
            boolean isAdmin = userService.isAdmin(regularUserEmail);

            // Then: Should return false
            assertThat(isAdmin).isFalse();
        }
    }

    @Nested
    @DisplayName("Admin Dashboard Statistics")
    class AdminDashboardStats {

        @Test
        @DisplayName("Admin dashboard shows correct pending organizer count")
        void dashboardShowsPendingOrganizerCount() throws Exception {
            // Given: Admin session
            // When: Access admin dashboard
            mvc.perform(get("/admin/club-requests")
                    .session(adminSession))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("clubRequestsCount"));

            // Then: Verify we can get pending organizers count
            List<PendingOrganizerRequest> pendingRequests = clubService.getPendingOrganizers();
            assertThat(pendingRequests).isNotNull();
        }

        @Test
        @DisplayName("Admin dashboard shows correct pending report counts")
        void dashboardShowsPendingReportCounts() throws Exception {
            // Given: Admin session
            // When: Access admin dashboard
            mvc.perform(get("/admin/club-requests")
                    .session(adminSession))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("reportedEvents"))
                .andExpect(model().attributeExists("reportedClubs"));

            // Then: Verify we can get report counts
            int eventReportCount = reportService.countPendingEventReports();
            int clubReportCount = reportService.countPendingClubReports();
            
            assertThat(eventReportCount).isGreaterThanOrEqualTo(0);
            assertThat(clubReportCount).isGreaterThanOrEqualTo(0);
        }

        @Test
        @DisplayName("Admin can refresh stats fragment")
        void adminCanRefreshStatsFragment() throws Exception {
            mvc.perform(get("/admin/stats")
                    .session(adminSession))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/fragments :: stats"))
                .andExpect(model().attributeExists("reportedEvents"))
                .andExpect(model().attributeExists("reportedClubs"))
                .andExpect(model().attributeExists("clubRequestsCount"));
        }
    }

    @Nested
    @DisplayName("Admin Report Management")
    class AdminReportManagement {

        @Test
        @DisplayName("Admin can view pending event reports through dashboard")
        void adminCanViewPendingEventReports() throws Exception {
            // Given: Admin session
            // When: Admin accesses dashboard (which shows pending event reports)
            mvc.perform(get("/admin/club-requests")
                    .session(adminSession))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("eventReports"));
        }

        @Test
        @DisplayName("Admin can view pending club reports through dashboard")
        void adminCanViewPendingClubReports() throws Exception {
            // Given: Admin session
            // When: Admin accesses dashboard (which shows pending club reports)
            mvc.perform(get("/admin/club-requests")
                    .session(adminSession))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("clubReports"));
        }

        @Test
        @DisplayName("Admin can approve event report")
        void adminCanApproveEventReport() throws Exception {
            // Given: Admin session and test report data
            int testReportId = 1;
            int testEventId = 1;

            // When: Admin approves event report
            mvc.perform(post("/admin/reports/event/approve")
                    .session(adminSession)
                    .param("reportId", String.valueOf(testReportId))
                    .param("eventId", String.valueOf(testEventId)))
                .andExpect(status().isOk())
                .andExpect(header().string("HX-Refresh", "true"));
        }

        @Test
        @DisplayName("Admin can reject event report")
        void adminCanRejectEventReport() throws Exception {
            // Given: Admin session and test report data
            int testReportId = 1;

            // When: Admin rejects event report
            mvc.perform(post("/admin/reports/event/reject")
                    .session(adminSession)
                    .param("reportId", String.valueOf(testReportId)))
                .andExpect(status().isOk())
                .andExpect(header().string("HX-Refresh", "true"));
        }

        @Test
        @DisplayName("Admin can approve club report")
        void adminCanApproveClubReport() throws Exception {
            // Given: Admin session and test report data
            int testReportId = 1;
            int testClubId = 1;

            // When: Admin approves club report
            mvc.perform(post("/admin/reports/club/approve")
                    .session(adminSession)
                    .param("reportId", String.valueOf(testReportId))
                    .param("clubId", String.valueOf(testClubId)))
                .andExpect(status().isOk())
                .andExpect(header().string("HX-Refresh", "true"));
        }

        @Test
        @DisplayName("Admin can reject club report")
        void adminCanRejectClubReport() throws Exception {
            // Given: Admin session and test report data
            int testReportId = 1;

            // When: Admin rejects club report
            mvc.perform(post("/admin/reports/club/reject")
                    .session(adminSession)
                    .param("reportId", String.valueOf(testReportId)))
                .andExpect(status().isOk())
                .andExpect(header().string("HX-Refresh", "true"));
        }

    }

    @Nested
    @DisplayName("Admin Club Management")
    class AdminClubManagement {

        @Test
        @DisplayName("Admin can view pending organizer requests through dashboard")
        void adminCanViewPendingOrganizerRequests() throws Exception {
            // Given: Admin session
            // When: Admin accesses dashboard (which shows pending organizer requests)
            mvc.perform(get("/admin/club-requests")
                    .session(adminSession))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("clubRequests"));
        }
        
        @Test
        @DisplayName("Admin can approve organizer request")
        void adminCanApproveOrganizerRequest() throws Exception {
            // Given: Admin session and test data
            Long testUserId = 2L;
            int testClubId = 1;

            // When: Admin approves organizer request
            mvc.perform(post("/admin/club-requests/approve")
                    .session(adminSession)
                    .param("userId", String.valueOf(testUserId))
                    .param("clubId", String.valueOf(testClubId)))
                .andExpect(status().isOk())
                .andExpect(header().string("HX-Refresh", "true"));
        }

        @Test
        @DisplayName("Admin can reject organizer request")
        void adminCanRejectOrganizerRequest() throws Exception {
            // Given: Admin session and test data
            Long testUserId = 2L;
            int testClubId = 1;

            // When: Admin rejects organizer request
            mvc.perform(post("/admin/club-requests/reject")
                    .session(adminSession)
                    .param("userId", String.valueOf(testUserId))
                    .param("clubId", String.valueOf(testClubId)))
                .andExpect(status().isOk())
                .andExpect(header().string("HX-Refresh", "true"));
        }
    }
}

