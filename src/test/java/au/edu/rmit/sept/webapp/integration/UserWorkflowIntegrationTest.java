package au.edu.rmit.sept.webapp.integration;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.services.ClubService;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.services.EventService;
import au.edu.rmit.sept.webapp.user.models.UserModel;
import au.edu.rmit.sept.webapp.user.services.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for complete user workflows and end-to-end scenarios.
 * These tests verify that multiple services work together correctly and
 * cover critical business logic that unit tests miss.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UserWorkflowIntegrationTest {

    @Autowired
    private UserService userService;
    @Autowired
    private ClubService clubService;
    @Autowired
    private EventService eventService;

    private Long testUserId;
    private int testClubId;
    private int testEventId;

    @BeforeEach
    void setUp() {
        // Use existing data from data.sql to avoid complex setup
        // User ID 1 exists in data.sql
        testUserId = 1L;
        
        // Club ID 1 exists in data.sql
        testClubId = 1;
        
        // Event ID 1 exists in data.sql
        testEventId = 1;
    }

    @Test
    @DisplayName("User can join a club and view club details")
    void userCanJoinClubAndViewDetails() {
        // Given: A registered user (from data.sql)
        // User 1 is already organizer of Club 1, so use User 1 and Club 2 (no existing relationship)
        Long userId = 1L;
        int clubId = 5; // Club 5 has no existing relationship with User 1

        // First ensure user is not already a member
        if (clubService.isUserMemberOfClub(userId, clubId)) {
            clubService.unenrollClub(userId, clubId);
        }

        // When: User joins a club
        boolean joined = clubService.joinClub(userId, clubId);
        assertThat(joined).isTrue();

        // Then: Verify user is a member of the club
        assertThat(clubService.isUserMemberOfClub(userId, clubId)).isTrue();

        // And: User can view club details
        ClubModel club = clubService.getClubById(clubId);
        assertThat(club).isNotNull();
        assertThat(club.getClubId()).isEqualTo(clubId);
    }

    @Test
    @DisplayName("User can leave a club after joining")
    void userCanLeaveClubAfterJoining() {
        // Given: A user who has joined a club
        Long userId = 1L;
        int clubId = 6; // Club 6 has no existing relationship with User 1
        
        // Ensure user is a member first
        clubService.joinClub(userId, clubId);
        assertThat(clubService.isUserMemberOfClub(userId, clubId)).isTrue();

        // When: User leaves the club
        boolean unenrolled = clubService.unenrollClub(userId, clubId);
        assertThat(unenrolled).isTrue();

        // Then: Verify user is no longer a member of the club
        assertThat(clubService.isUserMemberOfClub(userId, clubId)).isFalse();
    }

    @Test
    @DisplayName("User can search for events and view event details")
    void userCanSearchEventsAndViewDetails() {
        // Given: A registered user
        assertThat(testUserId).isNotNull();

        // When: User searches for events
        List<EventModel> events = eventService.searchEvents("party", 5);
        assertThat(events).isNotNull();

        // And: User can view event details (using getAllEvents since getEventById doesn't exist)
        List<EventModel> allEvents = eventService.getAllEvents();
        assertThat(allEvents).isNotNull();
        assertThat(allEvents).isNotEmpty();
    }

    @Test
    @DisplayName("User can get upcoming events")
    void userCanGetUpcomingEvents() {
        // Given: A registered user
        assertThat(testUserId).isNotNull();

        // When: User gets upcoming events
        List<EventModel> upcomingEvents = eventService.getUpcomingEventsForUser(testUserId);
        
        // Then: Should return events (may be empty if no upcoming events)
        assertThat(upcomingEvents).isNotNull();
    }

    @Test
    @DisplayName("User can get highlighted events")
    void userCanGetHighlightedEvents() {
        // Given: A registered user
        assertThat(testUserId).isNotNull();

        // When: User gets highlighted events
        List<EventModel> highlightedEvents = eventService.getHighlightedEvents(1, 5);
        
        // Then: Should return events (may be empty if no highlighted events)
        assertThat(highlightedEvents).isNotNull();
    }

    @Test
    @DisplayName("User can get trending events")
    void userCanGetTrendingEvents() {
        // Given: A registered user
        assertThat(testUserId).isNotNull();

        // When: User gets trending events
        List<EventModel> trendingEvents = eventService.getTrendingEvents(5);
        
        // Then: Should return events (may be empty if no trending events)
        assertThat(trendingEvents).isNotNull();
    }
}
