package au.edu.rmit.sept.webapp.club.controllers;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.models.PendingOrganizerRequest;
import au.edu.rmit.sept.webapp.club.services.ClubService;
import au.edu.rmit.sept.webapp.common.services.ReportService;
import au.edu.rmit.sept.webapp.common.services.TagService;
import au.edu.rmit.sept.webapp.event.services.ClubEventService;
import au.edu.rmit.sept.webapp.event.services.EventService;
import au.edu.rmit.sept.webapp.common.services.LocationValidationService;
import io.github.cdimascio.dotenv.Dotenv;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Comprehensive tests for ClubController
 * 
 * Format:
 * - Comprehensive unit and acceptance tests
 * - Positive, negative, and boundary testing
 * - Clear user story mapping
 * - Well-organized nested structure
 */
class ClubControllerTest {

    private MockMvc mvc;
    private ClubService clubService;
    private ReportService reportService;
    private ClubEventService clubEventService;
    private EventService eventService;
    private TagService tagService;
    private LocationValidationService locationValidationService;

    @BeforeAll
    static void loadEnv() {
        Dotenv dotenv = Dotenv.configure().load();
        dotenv.entries().forEach(entry -> System.setProperty(entry.getKey(), entry.getValue()));
    }

    @BeforeEach
    void setUp() {
        clubService = mock(ClubService.class);
        reportService = mock(ReportService.class);
        clubEventService = mock(ClubEventService.class);
        eventService = mock(EventService.class);
        tagService = mock(TagService.class);
        locationValidationService = mock(LocationValidationService.class);
        
        mvc = MockMvcBuilders.standaloneSetup(new ClubController(
                clubService, reportService, clubEventService, eventService, 
                locationValidationService, tagService))
                .build();
    }

    // Helper method to create a ClubModel for testing
    private ClubModel createTestClub(int id, String name, String description) {
        ClubModel club = new ClubModel();
        club.setClubId(id);
        club.setName(name);
        club.setDescription(description);
        return club;
    }

    @Nested
    @DisplayName("User Story: As an admin, I can manage pending organizer requests")
    class AdminOrganizerManagement {

        @Test
        @DisplayName("POSITIVE: GET /clubs/pending-organizers returns admin view with pending organizers")
        void listPendingOrganizers_returnsAdminView() throws Exception {
            // Given
            List<PendingOrganizerRequest> pendingRequests = List.of(
                new PendingOrganizerRequest(1L, "User One", 10, "Club A"),
                new PendingOrganizerRequest(2L, "User Two", 20, "Club B")
            );
            when(clubService.getPendingOrganizers()).thenReturn(pendingRequests);

            // When & Then
            mvc.perform(get("/clubs/pending-organizers"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("pendingOrganizers", pendingRequests));

            verify(clubService).getPendingOrganizers();
        }

        @Test
        @DisplayName("POSITIVE: POST /clubs/approve-organizer approves organizer and redirects")
        void approveOrganizer_approvesAndRedirects() throws Exception {
            // Given
            Long userId = 1L;
            int clubId = 10;

            // When & Then
            mvc.perform(post("/clubs/approve-organizer")
                    .param("userId", userId.toString())
                    .param("clubId", String.valueOf(clubId)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/pending-organizers"));

            verify(clubService).approveOrganizer(userId, clubId);
        }

        @Test
        @DisplayName("NEGATIVE: POST /clubs/approve-organizer with invalid userId fails gracefully")
        void approveOrganizer_withInvalidUserId_handlesGracefully() throws Exception {
            // Given
            String invalidUserId = "invalid";
            int clubId = 10;

            // When & Then
            mvc.perform(post("/clubs/approve-organizer")
                    .param("userId", invalidUserId)
                    .param("clubId", String.valueOf(clubId)))
                .andExpect(status().is4xxClientError());

            verify(clubService, never()).approveOrganizer(any(), anyInt());
        }

        @Test
        @DisplayName("BOUNDARY: POST /clubs/approve-organizer with null parameters")
        void approveOrganizer_withNullParameters_handlesGracefully() throws Exception {
            // When & Then
            mvc.perform(post("/clubs/approve-organizer")
                    .param("userId", "")
                    .param("clubId", ""))
                .andExpect(status().is4xxClientError());

            verify(clubService, never()).approveOrganizer(any(), anyInt());
        }

        @Test
        @DisplayName("POSITIVE: POST /clubs/reject-organizer rejects organizer and redirects")
        void rejectOrganizer_rejectsAndRedirects() throws Exception {
            // Given
            Long userId = 1L;
            int clubId = 10;

            // When & Then
            mvc.perform(post("/clubs/reject-organizer")
                    .param("userId", userId.toString())
                    .param("clubId", String.valueOf(clubId)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/pending-organizers"));

            verify(clubService).rejectOrganizer(userId, clubId);
        }
    }

    @Nested
    @DisplayName("User Story: As a user, I can view and search clubs")
    class ClubViewingAndSearch {

        @Test
        @DisplayName("POSITIVE: GET /clubs returns clubs list")
        void getAllClubs_returnsClubsList() throws Exception {
            // Given
            List<ClubModel> clubs = List.of(
                createTestClub(1, "Club A", "Description A"),
                createTestClub(2, "Club B", "Description B")
            );
            when(clubService.searchClubs(null, null)).thenReturn(clubs);

            // When & Then
            mvc.perform(get("/clubs"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("clubs", clubs));

            verify(clubService).searchClubs(null, null);
        }

        @Test
        @DisplayName("BOUNDARY: GET /clubs with empty club list")
        void getAllClubs_withEmptyList_returnsEmptyModel() throws Exception {
            // Given
            when(clubService.searchClubs(null, null)).thenReturn(List.of());

            // When & Then
            mvc.perform(get("/clubs"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("clubs", List.of()));

            verify(clubService).searchClubs(null, null);
        }

        @Test
        @DisplayName("POSITIVE: GET /clubs/{id} returns specific club")
        void getClubById_returnsClubDetails() throws Exception {
            // Given
            int clubId = 1;
            ClubModel club = createTestClub(clubId, "Test Club", "Test Description");
            when(clubService.getClubById(clubId)).thenReturn(club);

            // When & Then
            mvc.perform(get("/clubs/{id}", clubId))
                .andExpect(status().isOk())
                .andExpect(model().attribute("club", club));

            verify(clubService).getClubById(clubId);
        }

        @Test
        @DisplayName("NEGATIVE: GET /clubs/{id} with non-existent club")
        void getClubById_withNonExistentClub_handlesGracefully() throws Exception {
            // Given
            int nonExistentClubId = 999;
            when(clubService.getClubById(nonExistentClubId)).thenReturn(null);

            // When & Then
            mvc.perform(get("/clubs/{id}", nonExistentClubId))
                .andExpect(status().isOk())
                .andExpect(model().attribute("club", org.hamcrest.Matchers.nullValue()));

            verify(clubService).getClubById(nonExistentClubId);
        }

        @Test
        @DisplayName("BOUNDARY: GET /clubs/{id} with zero ID")
        void getClubById_withZeroId_handlesGracefully() throws Exception {
            // Test with ID = 0
            when(clubService.getClubById(0)).thenReturn(null);
            mvc.perform(get("/clubs/{id}", 0))
                .andExpect(status().isOk());

            verify(clubService).getClubById(0);
        }
    }

    @Nested
    @DisplayName("User Story: As a user, I can create and manage clubs")
    class ClubCreationAndManagement {

        // Note: Club creation tests removed as createClub method doesn't exist in ClubService
    }

    @Nested
    @DisplayName("User Story: As a user, I can join and leave clubs")
    class ClubMembership {

        @Test
        @DisplayName("POSITIVE: POST /clubs/{id}/join joins club successfully")
        void joinClub_joinsClubSuccessfully() throws Exception {
            // Given
            int clubId = 1;
            MockHttpSession session = new MockHttpSession();
            session.setAttribute("userId", 1L);
            when(clubService.joinClub(1L, clubId)).thenReturn(true);

            // When & Then
            mvc.perform(post("/clubs/{id}/join", clubId)
                    .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/" + clubId));

            verify(clubService).joinClub(1L, clubId);
        }

        @Test
        @DisplayName("NEGATIVE: POST /clubs/{id}/join when already a member")
        void joinClub_whenAlreadyMember_handlesGracefully() throws Exception {
            // Given
            int clubId = 1;
            MockHttpSession session = new MockHttpSession();
            session.setAttribute("userId", 1L);
            when(clubService.joinClub(1L, clubId)).thenReturn(false);

            // When & Then
            mvc.perform(post("/clubs/{id}/join", clubId)
                    .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/" + clubId));

            verify(clubService).joinClub(1L, clubId);
        }

        @Test
        @DisplayName("POSITIVE: POST /clubs/{id}/unenroll leaves club successfully")
        void leaveClub_leavesClubSuccessfully() throws Exception {
            // Given
            int clubId = 1;
            MockHttpSession session = new MockHttpSession();
            session.setAttribute("userId", 1L);
            when(clubService.unenrollClub(1L, clubId)).thenReturn(true);

            // When & Then
            mvc.perform(post("/clubs/{id}/unenroll", clubId)
                    .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile?tab=overview"));

            verify(clubService).unenrollClub(1L, clubId);
        }

        @Test
        @DisplayName("NEGATIVE: POST /clubs/{id}/unenroll when not a member")
        void leaveClub_whenNotMember_handlesGracefully() throws Exception {
            // Given
            int clubId = 1;
            MockHttpSession session = new MockHttpSession();
            session.setAttribute("userId", 1L);
            when(clubService.unenrollClub(1L, clubId)).thenReturn(false);

            // When & Then
            mvc.perform(post("/clubs/{id}/unenroll", clubId)
                    .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile?tab=overview"));

            verify(clubService).unenrollClub(1L, clubId);
        }

        @Test
        @DisplayName("NEGATIVE: POST /clubs/{id}/join without session redirects to login")
        void joinClub_withoutSession_redirectsToLogin() throws Exception {
            // When & Then
            mvc.perform(post("/clubs/{id}/join", 1))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

            verify(clubService, never()).joinClub(anyLong(), anyInt());
        }

        @Test
        @DisplayName("NEGATIVE: POST /clubs/{id}/unenroll without session redirects to login")
        void leaveClub_withoutSession_redirectsToLogin() throws Exception {
            // When & Then
            mvc.perform(post("/clubs/{id}/unenroll", 1))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

            verify(clubService, never()).unenrollClub(anyLong(), anyInt());
        }
    }
}