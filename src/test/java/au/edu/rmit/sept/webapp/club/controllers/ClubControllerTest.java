package au.edu.rmit.sept.webapp.club.controllers;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.models.PendingOrganizerRequest;
import au.edu.rmit.sept.webapp.club.repositories.ClubRepository;
import au.edu.rmit.sept.webapp.club.services.ClubService;
import au.edu.rmit.sept.webapp.common.services.ReportService;
import au.edu.rmit.sept.webapp.common.services.TagService;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.services.ClubEventService;
import au.edu.rmit.sept.webapp.event.services.EventService;
import au.edu.rmit.sept.webapp.common.services.LocationValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ClubControllerTest {

    private MockMvc mvc;

    private ClubService clubService;
    private ReportService reportService;
    private ClubEventService clubEventService;
    private EventService eventService;
    private TagService tagService;
    private LocationValidationService locationValidationService;

    @BeforeEach
    void setUp() {
        // Create mocks manually
        clubService = mock(ClubService.class);
        reportService = mock(ReportService.class);
        clubEventService = mock(ClubEventService.class);
        eventService = mock(EventService.class);
        tagService = mock(TagService.class);
        locationValidationService = mock(LocationValidationService.class);
        
        // Use standalone setup to avoid template resolution issues
        mvc = MockMvcBuilders.standaloneSetup(new ClubController(
                clubService, reportService, clubEventService, eventService, 
                locationValidationService, tagService))
                .build();
    }

    @Nested
    @DisplayName("Admin Organizer Management")
    class AdminOrganizerManagement {

        @Test
        @DisplayName("GET /clubs/pending-organizers returns admin view with pending organizers")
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
        @DisplayName("POST /clubs/approve-organizer approves organizer and redirects")
        void approveOrganizer_approvesAndRedirects() throws Exception {
            // Given
            Long userId = 1L;
            int clubId = 10;

            // When & Then
            mvc.perform(post("/clubs/approve-organizer")
                    .param("userId", userId.toString())
                    .param("clubId", String.valueOf(clubId)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/pending-organizers"))
                .andExpect(flash().attribute("message", "Organizer approved."));

            verify(clubService).approveOrganizer(userId, clubId);
        }

        @Test
        @DisplayName("POST /clubs/reject-organizer rejects organizer and redirects")
        void rejectOrganizer_rejectsAndRedirects() throws Exception {
            // Given
            Long userId = 1L;
            int clubId = 10;

            // When & Then
            mvc.perform(post("/clubs/reject-organizer")
                    .param("userId", userId.toString())
                    .param("clubId", String.valueOf(clubId)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/pending-organizers"))
                .andExpect(flash().attribute("message", "Organizer request rejected."));

            verify(clubService).rejectOrganizer(userId, clubId);
        }
    }

    @Nested
    @DisplayName("Club Creation and Organizer Requests")
    class ClubCreationAndOrganizerRequests {

        @Test
        @DisplayName("POST /clubs/create creates club with valid data and redirects")
        void createClub_withValidData_createsAndRedirects() throws Exception {
            // Given
            String name = "Test Club";
            String description = "Test Description";
            int clubId = 123;
            Long userId = 1L;

            when(clubService.createClubPending(name, description)).thenReturn(clubId);

            // When & Then
            mvc.perform(post("/clubs/create")
                    .sessionAttr("userId", userId)
                    .param("name", name)
                    .param("description", description))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile?tab=overview"))
                .andExpect(flash().attribute("message", "Club created and request sent for organizer approval."));

            verify(clubService).createClubPending(name, description);
            verify(clubService).addUserAsPendingOrganiser(userId, clubId);
            verify(clubService).notifyClubSubmission(userId, clubId);
        }

        @Test
        @DisplayName("POST /clubs/create with image upload processes image")
        void createClub_withImage_processesImage() throws Exception {
            // Given
            String name = "Test Club";
            String description = "Test Description";
            int clubId = 123;
            Long userId = 1L;
            byte[] imageData = "test image data".getBytes();
            MockMultipartFile image = new MockMultipartFile(
                "image", "test.jpg", "image/jpeg", imageData);

            when(clubService.createClubPending(name, description)).thenReturn(clubId);

            // When & Then
            mvc.perform(multipart("/clubs/create")
                    .file(image)
                    .sessionAttr("userId", userId)
                    .param("name", name)
                    .param("description", description))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile?tab=overview"));

            verify(clubService).setClubImage(clubId, imageData, "image/jpeg", "test.jpg");
        }

        @Test
        @DisplayName("POST /clubs/create with invalid image type still creates club but doesn't process image")
        void createClub_withInvalidImageType_createsClubWithoutImage() throws Exception {
            // Given
            String name = "Test Club";
            String description = "Test Description";
            int clubId = 123;
            Long userId = 1L;
            MockMultipartFile invalidImage = new MockMultipartFile(
                "image", "test.txt", "text/plain", "not an image".getBytes());

            when(clubService.createClubPending(name, description)).thenReturn(clubId);

            // When & Then
            mvc.perform(multipart("/clubs/create")
                    .file(invalidImage)
                    .sessionAttr("userId", userId)
                    .param("name", name)
                    .param("description", description))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile?tab=overview"))
                .andExpect(flash().attribute("message", "Club created and request sent for organizer approval."));

            // Verify club creation but not image processing
            verify(clubService).createClubPending(name, description);
            verify(clubService).addUserAsPendingOrganiser(userId, clubId);
            verify(clubService).notifyClubSubmission(userId, clubId);
            verify(clubService, never()).setClubImage(anyInt(), any(), anyString(), anyString());
        }

        @Test
        @DisplayName("POST /clubs/create without session redirects to login")
        void createClub_withoutSession_redirectsToLogin() throws Exception {
            // Given
            String name = "Test Club";
            String description = "Test Description";

            // When & Then
            mvc.perform(post("/clubs/create")
                    .param("name", name)
                    .param("description", description))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

            verify(clubService, never()).createClubPending(anyString(), anyString());
        }

        @Test
        @DisplayName("POST /clubs/request-organizer requests organizer role")
        void requestOrganizer_requestsRoleAndRedirects() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;

            // When & Then
            mvc.perform(post("/clubs/request-organizer")
                    .sessionAttr("userId", userId)
                    .param("clubId", String.valueOf(clubId)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile?tab=overview"))
                .andExpect(flash().attribute("message", "Request sent for organizer approval."));

            verify(clubService).addUserAsPendingOrganiser(userId, clubId);
        }

        @Test
        @DisplayName("POST /clubs/request-organizer without session redirects to login")
        void requestOrganizer_withoutSession_redirectsToLogin() throws Exception {
            // Given
            int clubId = 10;

            // When & Then
            mvc.perform(post("/clubs/request-organizer")
                    .param("clubId", String.valueOf(clubId)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

            verify(clubService, never()).addUserAsPendingOrganiser(anyLong(), anyInt());
        }
    }

    @Nested
    @DisplayName("Membership Actions")
    class MembershipActions {

        @Test
        @DisplayName("POST /clubs/{id}/join joins club successfully")
        void joinClub_successfullyJoinsAndRedirects() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;
            when(clubService.joinClub(userId, clubId)).thenReturn(true);

            // When & Then
            mvc.perform(post("/clubs/{id}/join", clubId)
                    .sessionAttr("userId", userId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/" + clubId))
                .andExpect(flash().attribute("message", "You have joined the club!"));

            verify(clubService).joinClub(userId, clubId);
        }

        @Test
        @DisplayName("POST /clubs/{id}/join when already member shows message")
        void joinClub_alreadyMember_showsMessage() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;
            when(clubService.joinClub(userId, clubId)).thenReturn(false);

            // When & Then
            mvc.perform(post("/clubs/{id}/join", clubId)
                    .sessionAttr("userId", userId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/" + clubId))
                .andExpect(flash().attribute("message", "You are already a member."));

            verify(clubService).joinClub(userId, clubId);
        }

        @Test
        @DisplayName("POST /clubs/{id}/join without session redirects to login")
        void joinClub_withoutSession_redirectsToLogin() throws Exception {
            // Given
            int clubId = 10;

            // When & Then
            mvc.perform(post("/clubs/{id}/join", clubId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

            verify(clubService, never()).joinClub(anyLong(), anyInt());
        }

        @Test
        @DisplayName("POST /clubs/{id}/unenroll leaves club successfully")
        void unenrollClub_successfullyLeavesAndRedirects() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;
            when(clubService.unenrollClub(userId, clubId)).thenReturn(true);

            // When & Then
            mvc.perform(post("/clubs/{id}/unenroll", clubId)
                    .sessionAttr("userId", userId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile?tab=overview"))
                .andExpect(flash().attribute("message", "You have left the club."));

            verify(clubService).unenrollClub(userId, clubId);
        }

        @Test
        @DisplayName("POST /clubs/{id}/unenroll when not member shows message")
        void unenrollClub_notMember_showsMessage() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;
            when(clubService.unenrollClub(userId, clubId)).thenReturn(false);

            // When & Then
            mvc.perform(post("/clubs/{id}/unenroll", clubId)
                    .sessionAttr("userId", userId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile?tab=overview"))
                .andExpect(flash().attribute("message", "You are not a member of this club."));

            verify(clubService).unenrollClub(userId, clubId);
        }

        @Test
        @DisplayName("POST /clubs/{id}/unenroll without session redirects to login")
        void unenrollClub_withoutSession_redirectsToLogin() throws Exception {
            // Given
            int clubId = 10;

            // When & Then
            mvc.perform(post("/clubs/{id}/unenroll", clubId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

            verify(clubService, never()).unenrollClub(anyLong(), anyInt());
        }
    }

    @Nested
    @DisplayName("Browsing")
    class Browsing {

        @Test
        @DisplayName("GET /clubs lists clubs for anonymous user")
        void listClubs_anonymousUser_showsAllClubs() throws Exception {
            // Given
            List<ClubModel> clubs = List.of(
                createClubModel(1, "Club A", "Description A"),
                createClubModel(2, "Club B", "Description B")
            );
            when(clubService.searchClubs(null, null)).thenReturn(clubs);

            // When & Then
            mvc.perform(get("/clubs"))
                .andExpect(status().isOk())
                .andExpect(view().name("club/club"))
                .andExpect(model().attribute("clubs", clubs))
                .andExpect(model().attributeDoesNotExist("yourClubs"))
                .andExpect(model().attribute("searchContext", "clubs"));

            verify(clubService).searchClubs(null, null);
            verify(clubService, never()).searchClubsExcludingUser(anyString(), anyString(), anyLong());
        }

        @Test
        @DisplayName("GET /clubs lists clubs for logged in user excluding joined clubs")
        void listClubs_loggedInUser_excludesJoinedClubs() throws Exception {
            // Given
            Long userId = 1L;
            List<ClubModel> allClubs = List.of(
                createClubModel(1, "Club A", "Description A"),
                createClubModel(2, "Club B", "Description B")
            );
            List<ClubModel> userClubs = List.of(
                createClubModel(3, "User Club", "User Description")
            );
            when(clubService.searchClubsExcludingUser(null, null, userId)).thenReturn(allClubs);
            when(clubService.getClubsForUser(userId)).thenReturn(userClubs);

            // When & Then
            mvc.perform(get("/clubs")
                    .sessionAttr("userId", userId))
                .andExpect(status().isOk())
                .andExpect(view().name("club/club"))
                .andExpect(model().attribute("clubs", allClubs))
                .andExpect(model().attribute("yourClubs", userClubs))
                .andExpect(model().attribute("searchContext", "clubs"));

            verify(clubService).searchClubsExcludingUser(null, null, userId);
            verify(clubService).getClubsForUser(userId);
        }

        @Test
        @DisplayName("GET /clubs with search query filters results")
        void listClubs_withSearchQuery_filtersResults() throws Exception {
            // Given
            String query = "test";
            String category = "sports";
            List<ClubModel> clubs = List.of(
                createClubModel(1, "Test Club", "Test Description")
            );
            when(clubService.searchClubs(query, category)).thenReturn(clubs);

            // When & Then
            mvc.perform(get("/clubs")
                    .param("q", query)
                    .param("category", category))
                .andExpect(status().isOk())
                .andExpect(view().name("club/club"))
                .andExpect(model().attribute("clubs", clubs))
                .andExpect(model().attribute("q", query))
                .andExpect(model().attribute("category", category));

            verify(clubService).searchClubs(query, category);
        }

        @Test
        @DisplayName("GET /clubs/{id} shows club detail page")
        void clubDetail_showsDetailPage() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;
            ClubModel club = createClubModel(clubId, "Test Club", "Test Description");
            List<EventModel> events = List.of();
            List<String> tags = List.of();

            when(clubService.getClubById(clubId)).thenReturn(club);
            when(clubService.isUserMemberOfClub(userId, clubId)).thenReturn(true);
            when(clubService.isUserOrganizerOfClub(userId, clubId)).thenReturn(false);
            when(clubService.countMembers(clubId)).thenReturn(5);
            when(clubEventService.getUpcomingEventsForClub(clubId)).thenReturn(events);
            when(tagService.getAllForNavbar()).thenReturn(tags);

            // When & Then
            mvc.perform(get("/clubs/{id}", clubId)
                    .sessionAttr("userId", userId))
                .andExpect(status().isOk())
                .andExpect(view().name("club/detail"))
                .andExpect(model().attribute("club", club))
                .andExpect(model().attribute("userId", userId))
                .andExpect(model().attribute("isMember", true))
                .andExpect(model().attribute("isOrganizer", false))
                .andExpect(model().attribute("memberCount", 5))
                .andExpect(model().attribute("clubEvents", events))
                .andExpect(model().attribute("allTags", tags))
                .andExpect(model().attribute("searchContext", "clubs"));

            verify(clubService).getClubById(clubId);
            verify(clubService).isUserMemberOfClub(userId, clubId);
            verify(clubService).isUserOrganizerOfClub(userId, clubId);
            verify(clubService).countMembers(clubId);
            verify(clubEventService).getUpcomingEventsForClub(clubId);
            verify(tagService).getAllForNavbar();
        }

        @Test
        @DisplayName("GET /clubs/{id} handles anonymous user")
        void clubDetail_anonymousUser_handlesGracefully() throws Exception {
            // Given
            int clubId = 10;
            ClubModel club = createClubModel(clubId, "Test Club", "Test Description");
            List<EventModel> events = List.of();
            List<String> tags = List.of();

            when(clubService.getClubById(clubId)).thenReturn(club);
            when(clubService.countMembers(clubId)).thenReturn(5);
            when(clubEventService.getUpcomingEventsForClub(clubId)).thenReturn(events);
            when(tagService.getAllForNavbar()).thenReturn(tags);

            // When & Then
            mvc.perform(get("/clubs/{id}", clubId))
                .andExpect(status().isOk())
                .andExpect(view().name("club/detail"))
                .andExpect(model().attribute("club", club))
                .andExpect(model().attribute("userId", (Object) null))
                .andExpect(model().attribute("isMember", false))
                .andExpect(model().attribute("isOrganizer", false))
                .andExpect(model().attribute("memberCount", 5));

            verify(clubService, never()).isUserMemberOfClub(anyLong(), anyInt());
            verify(clubService, never()).isUserOrganizerOfClub(anyLong(), anyInt());
        }

        @Test
        @DisplayName("GET /clubs/{id} handles countMembers exception gracefully")
        void clubDetail_handlesCountMembersException() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;
            ClubModel club = createClubModel(clubId, "Test Club", "Test Description");
            List<EventModel> events = List.of();
            List<String> tags = List.of();

            when(clubService.getClubById(clubId)).thenReturn(club);
            when(clubService.countMembers(clubId)).thenThrow(new RuntimeException("Database error"));
            when(clubService.isUserMemberOfClub(userId, clubId)).thenReturn(true);
            when(clubService.isUserOrganizerOfClub(userId, clubId)).thenReturn(false);
            when(clubEventService.getUpcomingEventsForClub(clubId)).thenReturn(events);
            when(tagService.getAllForNavbar()).thenReturn(tags);

            // When & Then
            mvc.perform(get("/clubs/{id}", clubId)
                    .sessionAttr("userId", userId))
                .andExpect(status().isOk())
                .andExpect(view().name("club/detail"))
                .andExpect(model().attribute("club", club))
                .andExpect(model().attribute("memberCount", 0)); // Should default to 0 on exception

            verify(clubService).countMembers(clubId);
        }

        @Test
        @DisplayName("GET /clubs/{id} handles tagService exception gracefully")
        void clubDetail_handlesTagServiceException() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;
            ClubModel club = createClubModel(clubId, "Test Club", "Test Description");
            List<EventModel> events = List.of();

            when(clubService.getClubById(clubId)).thenReturn(club);
            when(clubService.countMembers(clubId)).thenReturn(5);
            when(clubService.isUserMemberOfClub(userId, clubId)).thenReturn(true);
            when(clubService.isUserOrganizerOfClub(userId, clubId)).thenReturn(false);
            when(clubEventService.getUpcomingEventsForClub(clubId)).thenReturn(events);
            when(tagService.getAllForNavbar()).thenThrow(new RuntimeException("Service error"));

            // When & Then
            mvc.perform(get("/clubs/{id}", clubId)
                    .sessionAttr("userId", userId))
                .andExpect(status().isOk())
                .andExpect(view().name("club/detail"))
                .andExpect(model().attribute("club", club))
                .andExpect(model().attribute("allTags", List.of())); // Should default to empty list on exception

            verify(tagService).getAllForNavbar();
        }
    }

    @Nested
    @DisplayName("Club Management")
    class ClubManagement {

        @Test
        @DisplayName("POST /clubs/{id}/edit updates club details successfully")
        void editClub_successfullyUpdatesAndRedirects() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;
            String name = "Updated Name";
            String description = "Updated Description";
            when(clubService.updateClubDetails(userId, clubId, name, description)).thenReturn(true);

            // When & Then
            mvc.perform(post("/clubs/{id}/edit", clubId)
                    .sessionAttr("userId", userId)
                    .param("name", name)
                    .param("description", description))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/" + clubId))
                .andExpect(flash().attribute("message", "Club details updated."));

            verify(clubService).updateClubDetails(userId, clubId, name, description);
        }

        @Test
        @DisplayName("POST /clubs/{id}/edit when not authorized shows error")
        void editClub_notAuthorized_showsError() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;
            String name = "Updated Name";
            String description = "Updated Description";
            when(clubService.updateClubDetails(userId, clubId, name, description)).thenReturn(false);

            // When & Then
            mvc.perform(post("/clubs/{id}/edit", clubId)
                    .sessionAttr("userId", userId)
                    .param("name", name)
                    .param("description", description))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/" + clubId))
                .andExpect(flash().attribute("message", "You are not allowed to edit this club or provided data was invalid."));

            verify(clubService).updateClubDetails(userId, clubId, name, description);
        }

        @Test
        @DisplayName("POST /clubs/{id}/edit without session redirects to login")
        void editClub_withoutSession_redirectsToLogin() throws Exception {
            // Given
            int clubId = 10;
            String name = "Updated Name";
            String description = "Updated Description";

            // When & Then
            mvc.perform(post("/clubs/{id}/edit", clubId)
                    .param("name", name)
                    .param("description", description))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

            verify(clubService, never()).updateClubDetails(anyLong(), anyInt(), anyString(), anyString());
        }

        @Test
        @DisplayName("POST /clubs/{id}/delete deletes club successfully")
        void deleteClub_successfullyDeletesAndRedirects() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;
            when(clubService.deleteClub(userId, clubId)).thenReturn(true);

            // When & Then
            mvc.perform(post("/clubs/{id}/delete", clubId)
                    .sessionAttr("userId", userId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs"))
                .andExpect(flash().attribute("message", "Club deleted."));

            verify(clubService).deleteClub(userId, clubId);
        }

        @Test
        @DisplayName("POST /clubs/{id}/delete when not authorized shows error")
        void deleteClub_notAuthorized_showsError() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;
            when(clubService.deleteClub(userId, clubId)).thenReturn(false);

            // When & Then
            mvc.perform(post("/clubs/{id}/delete", clubId)
                    .sessionAttr("userId", userId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/" + clubId))
                .andExpect(flash().attribute("message", "You are not allowed to delete this club."));

            verify(clubService).deleteClub(userId, clubId);
        }

        @Test
        @DisplayName("POST /clubs/{id}/delete without session redirects to login")
        void deleteClub_withoutSession_redirectsToLogin() throws Exception {
            // Given
            int clubId = 10;

            // When & Then
            mvc.perform(post("/clubs/{id}/delete", clubId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

            verify(clubService, never()).deleteClub(anyLong(), anyInt());
        }

        @Test
        @DisplayName("POST /clubs/{id}/report reports club successfully")
        void reportClub_reportsAndRedirects() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;
            String reason = "Inappropriate content";

            // When & Then
            mvc.perform(post("/clubs/{id}/report", clubId)
                    .sessionAttr("userId", userId)
                    .param("reason", reason))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/" + clubId))
                .andExpect(flash().attribute("message", "Thank you for your report."));

            verify(reportService).reportClub(clubId, userId, reason);
        }

        @Test
        @DisplayName("POST /clubs/{id}/report without session redirects to login")
        void reportClub_withoutSession_redirectsToLogin() throws Exception {
            // Given
            int clubId = 10;
            String reason = "Inappropriate content";

            // When & Then
            mvc.perform(post("/clubs/{id}/report", clubId)
                    .param("reason", reason))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

            verify(reportService, never()).reportClub(anyInt(), anyLong(), anyString());
        }
    }

    @Nested
    @DisplayName("Event Creation")
    class EventCreation {

        @Test
        @DisplayName("POST /clubs/{id}/events/create creates event with valid data")
        void createEventForClub_withValidData_createsEvent() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;
            String name = "Test Event";
            String description = "Test Description";
            String date = "2025-12-31T18:00";
            String location = "Test Location";
            Integer capacity = 50;
            BigDecimal price = BigDecimal.valueOf(25.00);
            List<String> tags = List.of("sports", "social");
            Integer eventId = 123;

            when(locationValidationService.isValidLocation(location)).thenReturn(true);
            when(eventService.createEventForClub(eq(userId), eq(clubId), eq(name.trim()), 
                eq(description.trim()), any(LocalDateTime.class), eq(location), eq(capacity), 
                eq(price), isNull(), isNull(), isNull(), eq(tags))).thenReturn(eventId);

            // When & Then
            mvc.perform(post("/clubs/{id}/events/create", clubId)
                    .sessionAttr("userId", userId)
                    .param("name", name)
                    .param("description", description)
                    .param("date", date)
                    .param("location", location)
                    .param("capacity", capacity.toString())
                    .param("price", price.toString())
                    .param("tags", "sports", "social"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events/" + eventId))
                .andExpect(flash().attribute("message", "Event created."));

            verify(eventService).createEventForClub(eq(userId), eq(clubId), eq(name.trim()), 
                eq(description.trim()), any(LocalDateTime.class), eq(location), eq(capacity), 
                eq(price), isNull(), isNull(), isNull(), eq(tags));
            verify(eventService).notifyNewEvent(eventId, clubId, tags);
        }

        @Test
        @DisplayName("POST /clubs/{id}/events/create with image upload processes image")
        void createEventForClub_withImage_processesImage() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;
            String name = "Test Event";
            String description = "Test Description";
            String date = "2025-12-31T18:00";
            String location = "Test Location";
            Integer capacity = 50;
            BigDecimal price = BigDecimal.valueOf(25.00);
            List<String> tags = List.of("sports");
            Integer eventId = 123;
            byte[] imageData = "test image data".getBytes();
            MockMultipartFile image = new MockMultipartFile(
                "image", "test.jpg", "image/jpeg", imageData);

            when(locationValidationService.isValidLocation(location)).thenReturn(true);
            when(eventService.createEventForClub(eq(userId), eq(clubId), eq(name.trim()), 
                eq(description.trim()), any(LocalDateTime.class), eq(location), eq(capacity), 
                eq(price), eq(imageData), eq("image/jpeg"), eq("test.jpg"), eq(tags))).thenReturn(eventId);

            // When & Then
            mvc.perform(multipart("/clubs/{id}/events/create", clubId)
                    .file(image)
                    .sessionAttr("userId", userId)
                    .param("name", name)
                    .param("description", description)
                    .param("date", date)
                    .param("location", location)
                    .param("capacity", capacity.toString())
                    .param("price", price.toString())
                    .param("tags", "sports"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events/" + eventId))
                .andExpect(flash().attribute("message", "Event created."));

            verify(eventService).createEventForClub(eq(userId), eq(clubId), eq(name.trim()), 
                eq(description.trim()), any(LocalDateTime.class), eq(location), eq(capacity), 
                eq(price), eq(imageData), eq("image/jpeg"), eq("test.jpg"), eq(tags));
        }








        @Test
        @DisplayName("POST /clubs/{id}/events/create with invalid location shows validation error")
        void createEventForClub_withInvalidLocation_showsValidationError() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;
            String location = "Invalid Location";

            when(locationValidationService.isValidLocation(location)).thenReturn(false);

            // When & Then
            mvc.perform(post("/clubs/{id}/events/create", clubId)
                    .sessionAttr("userId", userId)
                    .param("name", "Test Event")
                    .param("description", "Test Description")
                    .param("date", "2025-12-31T18:00")
                    .param("location", location)
                    .param("capacity", "50")
                    .param("price", "25.00")
                    .param("tags", "sports"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/" + clubId))
                .andExpect(flash().attribute("message", "Please enter a valid place or address."));

            verify(eventService, never()).createEventForClub(anyLong(), anyInt(), anyString(), 
                anyString(), any(LocalDateTime.class), anyString(), anyInt(), any(BigDecimal.class), 
                any(), anyString(), anyString(), anyList());
        }


        @Test
        @DisplayName("POST /clubs/{id}/events/create when event creation fails shows error")
        void createEventForClub_whenCreationFails_showsError() throws Exception {
            // Given
            int clubId = 10;
            Long userId = 1L;
            String location = "Test Location";

            when(locationValidationService.isValidLocation(location)).thenReturn(true);
            when(eventService.createEventForClub(eq(userId), eq(clubId), anyString(), 
                anyString(), any(LocalDateTime.class), eq(location), anyInt(), any(BigDecimal.class), 
                isNull(), isNull(), isNull(), anyList())).thenReturn(null);

            // When & Then
            mvc.perform(post("/clubs/{id}/events/create", clubId)
                    .sessionAttr("userId", userId)
                    .param("name", "Test Event")
                    .param("description", "Test Description")
                    .param("date", "2025-12-31T18:00")
                    .param("location", location)
                    .param("capacity", "50")
                    .param("price", "25.00")
                    .param("tags", "sports"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clubs/" + clubId))
                .andExpect(flash().attribute("message", "You are not allowed to create events for this club or data was invalid."));

            verify(eventService).createEventForClub(eq(userId), eq(clubId), anyString(), 
                anyString(), any(LocalDateTime.class), eq(location), anyInt(), any(BigDecimal.class), 
                isNull(), isNull(), isNull(), anyList());
        }

        @Test
        @DisplayName("POST /clubs/{id}/events/create without session redirects to login")
        void createEventForClub_withoutSession_redirectsToLogin() throws Exception {
            // Given
            int clubId = 10;

            // When & Then
            mvc.perform(post("/clubs/{id}/events/create", clubId)
                    .param("name", "Test Event")
                    .param("description", "Test Description")
                    .param("date", "2025-12-31T18:00")
                    .param("location", "Test Location")
                    .param("capacity", "50")
                    .param("price", "25.00")
                    .param("tags", "sports"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

            verify(eventService, never()).createEventForClub(anyLong(), anyInt(), anyString(), 
                anyString(), any(LocalDateTime.class), anyString(), anyInt(), any(BigDecimal.class), 
                any(), anyString(), anyString(), anyList());
        }
    }

    @Nested
    @DisplayName("Image Streaming")
    class ImageStreaming {

        @Test
        @DisplayName("GET /clubs/{id}/image returns image when available")
        void getClubImage_withImage_returnsImage() throws Exception {
            // Given
            int clubId = 10;
            byte[] imageData = "test image data".getBytes();
            String contentType = "image/jpeg";
            String filename = "test.jpg";
            ClubRepository.ClubImage clubImage = new ClubRepository.ClubImage(imageData, contentType, filename);
            when(clubService.fetchClubImage(clubId)).thenReturn(clubImage);

            // When & Then
            mvc.perform(get("/clubs/{id}/image", clubId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", contentType))
                .andExpect(header().string("Cache-Control", "public, max-age=3600"))
                .andExpect(content().bytes(imageData));

            verify(clubService).fetchClubImage(clubId);
        }

        @Test
        @DisplayName("GET /clubs/{id}/image returns 404 when no image")
        void getClubImage_noImage_returnsNotFound() throws Exception {
            // Given
            int clubId = 10;
            when(clubService.fetchClubImage(clubId)).thenReturn(null);

            // When & Then
            mvc.perform(get("/clubs/{id}/image", clubId))
                .andExpect(status().isNotFound());

            verify(clubService).fetchClubImage(clubId);
        }

        @Test
        @DisplayName("GET /clubs/{id}/image returns 404 when empty image data")
        void getClubImage_emptyImageData_returnsNotFound() throws Exception {
            // Given
            int clubId = 10;
            ClubRepository.ClubImage emptyImage = new ClubRepository.ClubImage(new byte[0], "image/jpeg", "test.jpg");
            when(clubService.fetchClubImage(clubId)).thenReturn(emptyImage);

            // When & Then
            mvc.perform(get("/clubs/{id}/image", clubId))
                .andExpect(status().isNotFound());

            verify(clubService).fetchClubImage(clubId);
        }

        @Test
        @DisplayName("GET /clubs/{id}/image handles null content type gracefully")
        void getClubImage_nullContentType_handlesGracefully() throws Exception {
            // Given
            int clubId = 10;
            byte[] imageData = "test image data".getBytes();
            ClubRepository.ClubImage clubImage = new ClubRepository.ClubImage(imageData, null, "test.jpg");
            when(clubService.fetchClubImage(clubId)).thenReturn(clubImage);

            // When & Then
            mvc.perform(get("/clubs/{id}/image", clubId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/octet-stream")) // Should default to octet-stream
                .andExpect(header().string("Cache-Control", "public, max-age=3600"))
                .andExpect(content().bytes(imageData));

            verify(clubService).fetchClubImage(clubId);
        }
    }

    // Helper method to create ClubModel instances
    private ClubModel createClubModel(int id, String name, String description) {
        ClubModel club = new ClubModel();
        club.setClubId(id);
        club.setName(name);
        club.setDescription(description);
        return club;
    }
}
