package au.edu.rmit.sept.webapp.event.services;

import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ClubEventService {
    private final EventRepository eventRepository;

    public ClubEventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    public List<EventModel> getUpcomingEventsForClub(int clubId) {
        return eventRepository.findUpcomingEventsForClub(clubId);
    }
}
