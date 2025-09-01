package au.edu.rmit.sept.webapp.event.services;

import au.edu.rmit.sept.webapp.event.models.*;
import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import au.edu.rmit.sept.webapp.event.support.EventNotFoundException;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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
    public List<EventModel> getAllEvents() {
        return repository.findAllVisible();
    }

    public EventDetailVM getEventDetail(int eventId) {
        EventModel event = repository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId));

        List<String> tags = repository.findTagsByEventId(eventId);
        // organiser/club not used by UI yet, but prepared for later:
        var club = repository.findPrimaryClubByEventId(eventId).orElse(null);
        int members = (club == null) ? 0 : repository.countMembersForClub(club.getClubId());
        List<EventModel> more = repository.findMoreEvents(eventId, 3);

        String mapEmbed = null;
        if (event.getLocation() != null && !event.getLocation().isBlank()) {
            mapEmbed = "https://www.google.com/maps?q=" +
                    URLEncoder.encode(event.getLocation(), StandardCharsets.UTF_8) +
                    "&output=embed";
        }

        EventDetailVM vm = new EventDetailVM();
        vm.setEvent(event);
        vm.setTags(tags);
        vm.setClub(club);
        vm.setClubMembers(members);
        vm.setMoreEvents(more);
        vm.setMapEmbedUrl(mapEmbed);
        return vm;
    }
}
