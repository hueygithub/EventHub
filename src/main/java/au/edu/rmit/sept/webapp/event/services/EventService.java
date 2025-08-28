package au.edu.rmit.sept.webapp.event.services;


import au.edu.rmit.sept.webapp.event.models.Event;
import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EventService {

    // Create repository
    private final EventRepository repository;

    // Initialize repository
    public EventService(EventRepository repository) {
        this.repository = repository;
    }

    // Return visible events
    public List<Event> getAllEvents() {
        return repository.findAllVisible();
    }
}
