/**
 * Service layer for RSVP-related business logic.
 * Handles RSVP creation, cancellation, ticket purchase, and queries for events.
 */
package au.edu.rmit.sept.webapp.event.services;

import java.util.List;

import au.edu.rmit.sept.webapp.event.repositories.RsvpRepository;
import au.edu.rmit.sept.webapp.user.repositories.BadgeRepository;
import au.edu.rmit.sept.webapp.user.repositories.NotificationRepository;
import org.springframework.stereotype.Service;

@Service
public class RsvpService {
    private final RsvpRepository repo;
    private final EventService eventService;
    private final BadgeRepository badgeRepository;
    private final NotificationRepository notificationRepository;


    /**
     * Constructs an RsvpService with the required repository and event service.
     * @param repo RsvpRepository for RSVP data access
     * @param eventService EventService for event operations
     * @param badgeRepository BadgeRepository for badge assignment
     * @param notificationRepository NotificationRepository for user notifications
     */
    public RsvpService(RsvpRepository repo, EventService eventService, BadgeRepository badgeRepository, NotificationRepository notificationRepository) {
        this.repo = repo;
        this.eventService = eventService;
        this.badgeRepository = badgeRepository;
        this.notificationRepository = notificationRepository;
    }


    /**
     * Gets the RSVP ID for a user and event, if it exists.
     * @param userId User ID
     * @param eventId Event ID
     * @return RSVP ID or null if not found
     */
    public Integer getRsvpIdForUserAndEvent(long userId, int eventId) {
        return repo.findRsvpIdByUserAndEvent(userId, eventId);
    }


    /**
     * Ensure RSVP exists for user/event, incrementing by 1 if present.
     * Assigns a "Frequent Attendee" badge if the user RSVPs to 3 or more events from the same club.
     * Notifies the user when they receive the badge.
     * @param userId User ID
     * @param eventId Event ID
     */
    public void ensureRsvp(long userId, int eventId) {
        repo.addOrIncrementTickets(userId, eventId, 1);

        // Check if the user qualifies for the "Frequent Attendee" badge
        Integer clubId = repo.findClubIdByEventId(eventId);
        if (clubId != null) {
            int rsvpCount = repo.countRsvpsForUserInClub(userId, clubId);
            if (rsvpCount >= 3) {
                // Assign the badge
                badgeRepository.assignFrequentUserBadgeForClub(userId, clubId);

                // Fetch the club name
                String clubName = repo.findClubNameById(clubId);

                // Notify the user about the badge
                String message = "Congratulations! You have earned the 'Frequent Attendee of " + clubName + "' badge.";
                notificationRepository.createNotification(userId, message);
            }
        }
    }


    /**
     * Purchase tickets: add/increment RSVP and decrement event capacity.
     * @param userId User ID
     * @param eventId Event ID
     * @param quantity Number of tickets to purchase
     */
    public void purchaseTickets(long userId, int eventId, int quantity) {
        repo.addOrIncrementTickets(userId, eventId, quantity);
        eventService.decrementCapacity(eventId, quantity);
    }


    /**
     * Remove RSVP if present.
     * @param userId User ID
     * @param eventId Event ID
     * @return true if RSVP was deleted, false otherwise
     */
    public boolean cancelRsvp(long userId, int eventId) {
        return repo.delete(userId, eventId);
    }


    /**
     * Check if the user is RSVP’d for an event.
     * @param userId User ID
     * @param eventId Event ID
     * @return true if RSVP exists, false otherwise
     */
    public boolean isRsvp(long userId, int eventId) {
        return repo.exists(userId, eventId);
    }


    /**
     * Count total RSVPs for an event.
     * @param eventId Event ID
     * @return Number of RSVPs
     */
    public int countRsvps(int eventId) {
        return repo.countForEvent(eventId);
    }


    /**
     * Find all event IDs that a user has RSVPed to.
     * @param userId User ID
     * @return List of event IDs
     */
    public List<Integer> findEventIdsByUser(long userId) {
        return repo.findEventIdsByUser(userId);
    }
}
