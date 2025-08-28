package au.edu.rmit.sept.webapp.event.services;


import au.edu.rmit.sept.webapp.event.models.Event;
import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EventService {

    private final EventRepository repository;

    public EventService(EventRepository repository) {
        this.repository = repository;
    }

    public List<Event> getAllEvents() {
        // Use visible by default
        return repository.findAllVisible();
    }
}
