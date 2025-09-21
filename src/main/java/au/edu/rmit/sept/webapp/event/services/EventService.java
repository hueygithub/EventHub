
package au.edu.rmit.sept.webapp.event.services;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.event.models.EventDetailVM;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import au.edu.rmit.sept.webapp.event.support.EventNotFoundException;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class EventService {

    public List<EventModel> getUpcomingEventsForUser(long userId) {
        return repository.findUpcomingForUser(userId);
    }

    public List<EventModel> getPastEventsForUser(long userId) {
        return repository.findPastForUser(userId);
    }

    /** Returns the current available capacity for an event (capacity - RSVPs). */
    public int getAvailableCapacity(int eventId) {
        return repository.getAvailableCapacity(eventId);
    }

    /** Decrements the event's capacity by the given quantity. */
    public void decrementCapacity(int eventId, int quantity) {
        repository.decrementCapacity(eventId, quantity);
    }
    private final EventRepository repository;
    public EventService(EventRepository repository) { this.repository = repository; }

    public List<EventModel> getAllEvents() { return repository.findAllVisible(); }

    public List<EventModel> searchEvents(String q, String category, String price, String dates) {
        String _q = trimOrNull(q);
        String _c = trimOrNull(category);
        String _p = trimOrNull(price);
        String _d = trimOrNull(dates);

        boolean noFilters = isBlank(_q) && isBlank(_c) && isBlank(_p) && isBlank(_d);
        return noFilters ? repository.findAllVisible()
                         : repository.search(_q, _c, _p, _d);
    }

    public List<EventModel> getHighlightedEvents(Integer userId, int limit) {
    if (userId != null) {
        var matches = repository.findHighlightedByUser(userId, limit);
        if (!matches.isEmpty()) return matches;
    }
    return repository.findUpcoming(limit);
}

public List<EventModel> searchEvents(String q, int limit) {
    if (q == null || q.isBlank()) return List.of();
    return repository.searchTopN(q, limit);
}

    public EventDetailVM getEventDetail(int eventId) {
        var event = repository.findById(eventId).orElseThrow(() -> new EventNotFoundException(eventId));
        var tags = repository.findTagsByEventId(eventId);
        var club = repository.findPrimaryClubByEventId(eventId); // now returns ClubModel
        int members = (club == null) ? 0 : repository.countMembersForClub(club.getClubId());
        var more = repository.findMoreEvents(eventId, 3);

        String mapEmbed = null;
        if (event.getLocation() != null && !event.getLocation().isBlank()) {
            mapEmbed = "https://www.google.com/maps?q=" +
                    URLEncoder.encode(event.getLocation(), StandardCharsets.UTF_8) + "&output=embed";
        }

        var vm = new EventDetailVM();
        vm.setEvent(event);
        vm.setTags(tags);
        vm.setClub(club); // now a ClubModel
        vm.setClubMembers(members);
        vm.setMoreEvents(more);
        vm.setMapEmbedUrl(mapEmbed);
        return vm;
    }

    // Trending = popularity (RSVPs) first, with small nudges (free, recency).
    public List<EventModel> getTrendingEvents(int limit) {
        var list = repository.findTrending(limit);   // <- your new repo method
        if (list.isEmpty()) list = repository.findUpcoming(limit); // safe fallback
        return list;
    }

    // Convenience overload (≈ 3 rows on lg screens)
    public List<EventModel> getTrendingEvents() {
        return getTrendingEvents(9);
    }

    private static String trimOrNull(String s) { return s == null ? null : s.trim(); }
    private static boolean isBlank(String s) { return s == null || s.isBlank(); }
}
