// src/main/java/au/edu/rmit/sept/webapp/event/services/RsvpService.java
package au.edu.rmit.sept.webapp.event.services;

import au.edu.rmit.sept.webapp.event.repositories.RsvpRepository;
import org.springframework.stereotype.Service;

@Service
public class RsvpService {
    private final RsvpRepository repo;

    public RsvpService(RsvpRepository repo) { this.repo = repo; }

    public void ensureRsvp(long userId, int eventId) {
        repo.insertIfAbsent(userId, eventId);
    }
}
