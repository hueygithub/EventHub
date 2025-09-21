

package au.edu.rmit.sept.webapp.event.services;

import java.util.List;

import au.edu.rmit.sept.webapp.event.repositories.RsvpRepository;
import org.springframework.stereotype.Service;

@Service
public class RsvpService {

    public Integer getRsvpIdForUserAndEvent(long userId, int eventId) {
        return repo.findRsvpIdByUserAndEvent(userId, eventId);
    }
    private final RsvpRepository repo;

    public RsvpService(RsvpRepository repo) {
        this.repo = repo;
    }

    /** Add RSVP if not already present. */
    public void ensureRsvp(long userId, int eventId) {
        repo.insertIfAbsent(userId, eventId);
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
