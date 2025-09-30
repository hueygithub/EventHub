

/**
 * Service layer for event-related business logic.
 * Handles event search, trending, details, RSVP, and club/event associations.
 */
package au.edu.rmit.sept.webapp.event.services;

import au.edu.rmit.sept.webapp.club.repositories.ClubRepository;
import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.event.models.EventDetailVM;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import au.edu.rmit.sept.webapp.event.support.EventNotFoundException;
import au.edu.rmit.sept.webapp.user.repositories.NotificationRepository;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
 

@Service
public class EventService {


    /**
     * Gets upcoming events for a specific user.
     * @param userId User ID
     * @return List of upcoming EventModel
     */
    public List<EventModel> getUpcomingEventsForUser(long userId) {
        return repository.findUpcomingForUser(userId);
    }


    /**
     * Gets past events for a specific user.
     * @param userId User ID
     * @return List of past EventModel
     */
    public List<EventModel> getPastEventsForUser(long userId) {
        return repository.findPastForUser(userId);
    }


    /**
     * Returns the current available capacity for an event (capacity - RSVPs).
     * @param eventId Event ID
     * @return Number of available tickets
     */
    public int getAvailableCapacity(int eventId) {
        return repository.getAvailableCapacity(eventId);
    }


    /**
     * Decrements the event's capacity by the given quantity.
     * @param eventId Event ID
     * @param quantity Number of tickets to decrement
     */
    public void decrementCapacity(int eventId, int quantity) {
        repository.decrementCapacity(eventId, quantity);
    }
    private final EventRepository repository;
    private final NotificationRepository notificationRepository;
    private final ClubRepository clubRepository;

    /**
     * Constructs an EventService with the required EventRepository.
     * @param repository EventRepository for data access
     */
    public EventService(EventRepository repository, NotificationRepository notificationRepository, ClubRepository clubRepository) {
        this.repository = repository;
        this.notificationRepository = notificationRepository;
        this.clubRepository = clubRepository;
    }


    /**
     * Gets all visible (non-deleted, future) events.
     * @return List of EventModel
     */
    public List<EventModel> getAllEvents() { return repository.findAllVisible(); }


    /**
     * Searches for events with optional filters.
     * @param q Search query
     * @param category Category filter
     * @param price Price filter
     * @param dates Date filter
     * @return List of EventModel
     */
    public List<EventModel> searchEvents(String q, String category, String price, String dates) {
        String _q = trimOrNull(q);
        String _c = trimOrNull(category);
        String _p = trimOrNull(price);
        String _d = trimOrNull(dates);

        boolean noFilters = isBlank(_q) && isBlank(_c) && isBlank(_p) && isBlank(_d);
        return noFilters ? repository.findAllVisible()
                         : repository.search(_q, _c, _p, _d);
    }

    /** Returns event IDs from the list that the user organizes. */
    public List<Integer> findOrganizedEventIds(long userId, List<Integer> eventIds) {
        return repository.findOrganizedEventIdsForUser(userId, eventIds);
    }


    /**
     * Gets highlighted events for a user based on their tags, or upcoming events as fallback.
     * @param userId User ID (nullable)
     * @param limit Maximum number of events
     * @return List of EventModel
     */
    public List<EventModel> getHighlightedEvents(Integer userId, int limit) {
        if (userId != null) {
            var matches = repository.findHighlightedByUser(userId, limit);
            if (!matches.isEmpty()) return matches;
        }
        return repository.findUpcoming(limit);
    }


    /**
     * Searches for top N events matching a query string.
     * @param q Search query
     * @param limit Maximum number of events
     * @return List of EventModel
     */
    public List<EventModel> searchEvents(String q, int limit) {
        if (q == null || q.isBlank()) return List.of();
        return repository.searchTopN(q, limit);
    }


    /**
     * Gets the detailed view model for a specific event, including tags, club, members, and map.
     * @param eventId Event ID
     * @return EventDetailVM for the event
     */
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

    /**
     * Checks whether the user is an organiser for any club that owns this event.
     */
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public boolean isOrganizerForEvent(long userId, int eventId) {
        return repository.isOrganizerForEvent(userId, eventId);
    }

    /**
     * Updates an event's editable fields. Only organisers of the owning club(s) can edit.
     * Returns true if updated, false if not permitted or not found.
     */
    @org.springframework.transaction.annotation.Transactional
    public boolean updateEventDetails(long userId,
                                      int eventId,
                                      String name,
                                      String description,
                                      LocalDateTime date,
                                      String location,
                                      Integer capacity,
                                      java.math.BigDecimal price) {
        if (!repository.isOrganizerForEvent(userId, eventId)) return false;
        // Capture old state for diff notifications
        var beforeOpt = repository.findById(eventId);
        var before = beforeOpt.orElse(null);
    int updated = repository.updateEventDetails(eventId, name, description, date, location, capacity, price);
        if (updated <= 0) return false;

        // Diff and notify RSVP'd users
        try {
            String eventName = repository.getEventNameById(eventId);
            java.util.List<Long> rsvpUsers = repository.listRsvpUserIdsByEvent(eventId);
            java.util.function.Consumer<String> notifyAll = (msg) -> {
                for (Long uid : rsvpUsers) if (uid != null && uid != userId) notificationRepository.create("event_updated", msg, uid);
            };

            // Specific changes
            if (before != null) {
                // Reschedule (date change)
                java.time.LocalDateTime oldDate = before.getDate();
                if ((oldDate == null && date != null) || (oldDate != null && !oldDate.equals(date))) {
                    String when = date != null ? date.format(java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM yyyy h:mm a")) : "";
                    String msg = (eventName == null || eventName.isBlank())
                            ? "An event you RSVPed to has been rescheduled to " + when + "."
                            : "'" + eventName + "' has been rescheduled to " + when + ".";
                    for (Long uid : rsvpUsers) if (uid != null && uid != userId) notificationRepository.create("event_rescheduled", msg, uid);
                }
                // Price change
                java.math.BigDecimal oldPrice = before.getPrice();
                boolean priceChanged = (oldPrice == null && price != null) || (oldPrice != null && (price == null || oldPrice.compareTo(price) != 0));
                if (priceChanged) {
                    String from = oldPrice == null ? "free" : (oldPrice.compareTo(java.math.BigDecimal.ZERO) == 0 ? "free" : "$" + oldPrice);
                    String to   = (price == null || price.compareTo(java.math.BigDecimal.ZERO) == 0) ? "free" : "$" + price;
                    String msg = (eventName == null || eventName.isBlank())
                            ? ("Ticket price changed from " + from + " to " + to + ".")
                            : ("Price for '" + eventName + "' changed from " + from + " to " + to + ".");
                    for (Long uid : rsvpUsers) if (uid != null && uid != userId) notificationRepository.create("price_changed", msg, uid);
                }
                // Generic details update (name/location/description)
                boolean basicChanged = false;
                if (before.getName() != null ? !before.getName().equals(name) : name != null) basicChanged = true;
                if (before.getLocation() != null ? !before.getLocation().equals(location) : location != null) basicChanged = true;
                if (before.getDescription() != null ? !before.getDescription().equals(description) : description != null) basicChanged = true;
                if (basicChanged) {
                    String msg = (eventName == null || eventName.isBlank())
                            ? "An event you RSVPed to was updated."
                            : "'" + eventName + "' details were updated.";
                    notifyAll.accept(msg);
                }

                // Capacity cross-zero change notifications to organiser
                Integer oldCap = before.getCapacity();
                boolean soldOut = (oldCap != null && oldCap > 0) && (capacity != null && capacity == 0);
                boolean released = (oldCap != null && oldCap == 0) && (capacity != null && capacity > 0);
                if (soldOut || released) {
                    Long organiserId = repository.getOrganiserIdByEventId(eventId);
                    if (organiserId != null) {
                        String msg = (eventName == null || eventName.isBlank()) ?
                                (soldOut ? "Your event is sold out." : "Seats have been released.") :
                                (soldOut ? ("'" + eventName + "' is sold out.") : ("Seats released for '" + eventName + "'."));
                        notificationRepository.create(soldOut ? "capacity_sold_out" : "capacity_released", msg, organiserId);
                    }
                }
            }
        } catch (Exception ignored) { }

        return true;
    }

    /** Update event tags (full replace). Only organisers of owning club(s) can edit. */
    @org.springframework.transaction.annotation.Transactional
    public boolean replaceEventTags(long userId, int eventId, List<String> tags) {
        if (!repository.isOrganizerForEvent(userId, eventId)) return false;
        repository.replaceEventTags(eventId, tags);
        return true;
    }

    /**
     * Deletes (soft) an event. Notifies all RSVPed users that the event was removed.
     * Returns true if deleted, false if not permitted or not found.
     */
    @org.springframework.transaction.annotation.Transactional
    public boolean deleteEvent(long userId, int eventId) {
        if (!repository.isOrganizerForEvent(userId, eventId)) return false;
        // gather info before delete
        String name = repository.getEventNameById(eventId);
        List<Long> rsvpUsers = new ArrayList<>(repository.listRsvpUserIdsByEvent(eventId));

        int n = repository.softDeleteEvent(eventId);
        // clean RSVPs to avoid dangling tickets
        repository.deleteAllRsvpsForEvent(eventId);

        if (n > 0) {
            String msg = (name == null || name.isBlank())
                    ? "An event you RSVPed to was removed by its organisers."
                    : "Event '" + name + "' was removed by its organisers.";
            for (Long uid : rsvpUsers) {
                // don't notify the actor if present in RSVP list
                if (uid != null && uid != userId) {
                    notificationRepository.create("event_deleted", msg, uid);
                }
            }
            return true;
        }
        return false;
    }


    /**
     * Gets trending events (by popularity, free, recency), with fallback to upcoming.
     * @param limit Maximum number of events
     * @return List of trending EventModel
     */
    public List<EventModel> getTrendingEvents(int limit) {
        var list = repository.findTrending(limit);   // <- your new repo method
        if (list.isEmpty()) list = repository.findUpcoming(limit); // safe fallback
        return list;
    }


    /**
     * Convenience overload for trending events (default 9).
     * @return List of trending EventModel
     */
    public List<EventModel> getTrendingEvents() {
        return getTrendingEvents(9);
    }

    /** Returns the primary club associated with an event (or null). */
    public ClubModel getPrimaryClubForEvent(int eventId) {
        return repository.findPrimaryClubByEventId(eventId);
    }

    /** Returns organiser userId for an event (nullable). */
    public Long getOrganiserIdByEventId(int eventId) { return repository.getOrganiserIdByEventId(eventId); }

    /** Notify club members and users with matching tags about a new event. */
    @org.springframework.transaction.annotation.Transactional
    public void notifyNewEvent(int eventId, int clubId, java.util.List<String> tags) {
        String name = repository.getEventNameById(eventId);
        String clubName = clubRepository.getClubNameById(clubId);
        String baseMsg = (name == null || name.isBlank()) ? "A new event was posted." : ("New event '" + name + "' was posted.");
        // Club members (exclude organiser if present)
        try {
            java.util.List<Long> memberIds = clubRepository.listMemberIdsByClub(clubId);
            Long organiserId = getOrganiserIdByEventId(eventId);
            String msg = (clubName == null || clubName.isBlank()) ? baseMsg : (baseMsg + " From club '" + clubName + "'.");
            for (Long uid : memberIds) {
                if (uid != null && (organiserId == null || !uid.equals(organiserId))) {
                    notificationRepository.create("new_event", msg, uid);
                }
            }
        } catch (Exception ignored) { }
        // Users with matching tags
        try {
            java.util.List<String> clean = (tags == null) ? java.util.List.of() : tags.stream()
                .filter(java.util.Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).map(String::toLowerCase).distinct().toList();
            if (!clean.isEmpty()) {
                var tagUsers = repository.listUserIdsWithAnyTags(clean);
                Long organiserId = getOrganiserIdByEventId(eventId);
                String msg = baseMsg;
                for (Long uid : tagUsers) {
                    if (uid != null && (organiserId == null || !uid.equals(organiserId))) {
                        notificationRepository.create("new_event_tag", msg, uid);
                    }
                }
            }
        } catch (Exception ignored) { }
    }


    /**
     * Trims a string or returns null if input is null.
     * @param s Input string
     * @return Trimmed string or null
     */
    private static String trimOrNull(String s) { return s == null ? null : s.trim(); }

    /**
     * Checks if a string is null or blank.
     * @param s Input string
     * @return true if null or blank, false otherwise
     */
    private static boolean isBlank(String s) { return s == null || s.isBlank(); }

    /**
     * Creates a new event for a club if the user is an organiser of that club.
     * Returns the new EventID, or null if not authorized or input invalid.
     * Supports direct binary image upload stored in DB.
     */
    @org.springframework.transaction.annotation.Transactional
    public Integer createEventForClub(Long userId,
                                      int clubId,
                                      String name,
                                      String description,
                                      java.time.LocalDateTime date,
                                      String location,
                                      Integer capacity,
                                      java.math.BigDecimal price,
                                      byte[] imageData,
                                      String imageContentType,
                                      String imageFilename,
                                      java.util.List<String> tags) {
        if (userId == null) return null;
        // Authorize
        if (!clubRepository.isUserOrganizerOfClub(userId, clubId)) return null;
        // Basic validation
        String nm = name == null ? null : name.trim();
        String loc = location == null ? null : location.trim();
        if (nm == null || nm.isEmpty() || nm.length() > 200) return null;
        if (loc == null || loc.isEmpty() || loc.length() > 200) return null;
    // Require at least one valid predefined tag
    java.util.List<String> cleanTags = (tags == null) ? java.util.List.of() : tags.stream()
        .filter(java.util.Objects::nonNull)
        .map(String::trim)
        .filter(s -> !s.isEmpty())
        .distinct()
        .toList();
    if (cleanTags.isEmpty()) return null;
    // Ensure at least one provided tag maps to an existing TagID (no ad-hoc creation)
    java.util.List<Long> tagIds = cleanTags.stream()
        .map(repository::findTagIdByName)
        .filter(java.util.Objects::nonNull)
        .distinct()
        .toList();
    if (tagIds.isEmpty()) return null;
        // Create event and link to club
    Integer eventId = repository.createEvent(userId, nm, description, date, loc, capacity, price);
        if (eventId == null) return null;
        // If binary image was uploaded, store in DB
        if (imageData != null && imageData.length > 0) {
            try { repository.setEventImage(eventId, imageData, imageContentType, imageFilename); } catch (Exception ignored) {}
        }
        repository.linkEventToClub(clubId, eventId);
    repository.replaceEventTags(eventId, cleanTags);
        return eventId;
    }

    /* --------------------------------- Images --------------------------------- */
    @org.springframework.transaction.annotation.Transactional
    public void setEventImage(int eventId, byte[] data, String contentType, String filename) {
        if (data == null || data.length == 0) return;
        repository.setEventImage(eventId, data, contentType, filename);
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public au.edu.rmit.sept.webapp.event.repositories.EventRepository.EventImage fetchEventImage(int eventId) {
        return repository.fetchEventImage(eventId);
    }

    /** Builds a CSV of attendees (Name,Email,Quantity) if user is organizer; returns null if unauthorized. */
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public byte[] exportAttendeesCsv(Long userId, int eventId) {
        if (userId == null || !repository.isOrganizerForEvent(userId, eventId)) return null;
        var rows = repository.listAttendeesByEvent(eventId);
        StringBuilder sb = new StringBuilder();
        sb.append("Name,Email,Quantity\n");
        for (var r : rows) {
            // Basic CSV escaping for commas/quotes
            String name = csv(r.name());
            String email = csv(r.email());
            String qty = r.quantity() == null ? "" : r.quantity().toString();
            sb.append(name).append(',').append(email).append(',').append(qty).append('\n');
        }
        return sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private static String csv(String s) {
        if (s == null) return "";
        boolean needsQuotes = s.contains(",") || s.contains("\"") || s.contains("\n");
        String t = s.replace("\"", "\"\"");
        return needsQuotes ? ('"' + t + '"') : t;
    }
}
