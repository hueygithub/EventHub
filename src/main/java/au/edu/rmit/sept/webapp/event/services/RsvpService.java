
package au.edu.rmit.sept.webapp.event.services;

import java.util.List;

import au.edu.rmit.sept.webapp.event.repositories.RsvpRepository;
import org.springframework.stereotype.Service;

@Service
public class RsvpService {
    private final RsvpRepository repo;
    private final EventService eventService;

    public RsvpService(RsvpRepository repo, EventService eventService) {
        this.repo = repo;
        this.eventService = eventService;
    }

    public Integer getRsvpIdForUserAndEvent(long userId, int eventId) {
        return repo.findRsvpIdByUserAndEvent(userId, eventId);
    }

    /** Ensure RSVP exists for user/event, incrementing by 1 if present. */
    public void ensureRsvp(long userId, int eventId) {
        repo.addOrIncrementTickets(userId, eventId, 1);
    }

    /** Purchase tickets: add/increment RSVP and decrement event capacity. */
    public void purchaseTickets(long userId, int eventId, int quantity) {
        repo.addOrIncrementTickets(userId, eventId, quantity);
        eventService.decrementCapacity(eventId, quantity);
    }

    /** Remove RSVP if present. Returns true if something was deleted. */
    public boolean cancelRsvp(long userId, int eventId) {
        return repo.delete(userId, eventId);
    }

    /** Check if the user is RSVP’d. */
    public boolean isRsvp(long userId, int eventId) {
        return repo.exists(userId, eventId);
    }

    /** Count total RSVPs for an event. */
    public int countRsvps(int eventId) {
        return repo.countForEvent(eventId);
    }

    public List<Integer> findEventIdsByUser(long userId) {
        return repo.findEventIdsByUser(userId);
    }
}
