

/**
 * Controller for handling event-related web requests, including listing, searching,
 * viewing details, RSVPing/un-RSVPing, and ticket management for events.
 * Maps to /events endpoints and provides API for event suggestions.
 */
package au.edu.rmit.sept.webapp.event.controllers;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.common.services.LocationValidationService;
import au.edu.rmit.sept.webapp.common.services.TagService;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.models.EventSuggestDTO;
import au.edu.rmit.sept.webapp.event.models.GalleryComment;
import au.edu.rmit.sept.webapp.event.services.EventService;
import au.edu.rmit.sept.webapp.event.services.RsvpService;
import au.edu.rmit.sept.webapp.user.repositories.NotificationRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Controller
public class EventController {

    private final EventService service;
    private final RsvpService rsvpService;
    private final TagService tagService;
    private final LocationValidationService locationValidationService;
    // Optional in test slice; will be null in @WebMvcTest unless provided as @MockBean
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private NotificationRepository notificationRepository;


    /**
     * Constructs an EventController with required services.
     * @param service EventService for event operations
     * @param rsvpService RsvpService for RSVP operations
     */
    public EventController(EventService service, RsvpService rsvpService, TagService tagService, LocationValidationService locationValidationService) {
        this.service = service;
        this.rsvpService = rsvpService;
        this.tagService = tagService;
        this.locationValidationService = locationValidationService;
    }

    /**
     * Handles POST request to un-RSVP the current user from an event.
     * @param id Event ID
     * @param session HTTP session for user authentication
     * @return Redirect to profile overview
     */
    @PostMapping("/events/{id}/unrsvp")
    public String unrsvpEvent(@PathVariable int id, HttpSession session, RedirectAttributes ra) {
        Object userIdObj = session.getAttribute("userId");
        Long userId = null;
        if (userIdObj instanceof Long l) userId = l;
        else if (userIdObj instanceof Integer i) userId = i.longValue();
        else if (userIdObj instanceof String s) {
            try { userId = Long.valueOf(s); } catch (NumberFormatException ignore) {}
        }
        if (userId != null) {
            boolean removed = rsvpService.cancelRsvp(userId, id);
        if (removed) {
                try {
                    var vm = service.getEventDetail(id);
                    String name = vm.getEvent() != null ? vm.getEvent().getName() : null;
                    String msg = (name == null || name.isBlank())
                ? "Your RSVP was cancelled."
                : "Your RSVP for '" + name + "' was cancelled.";
                    if (notificationRepository != null) {
                        notificationRepository.create("rsvp_cancelled", msg, userId);
                    }
            ra.addFlashAttribute("message", msg);
                } catch (Exception ignored) { }
            }
        }
        return "redirect:/profile?tab=overview";
    }


    /**
     * Handles GET request for the landing page ("/").
     * Shows trending events.
     * @param model Model for view attributes
     * @return View name for landing page
     */
    @GetMapping("/")
    public String landing(Model model, HttpSession session) {
        var trending = service.getTrendingEvents(9);
        model.addAttribute("trending", trending);
        // If logged in, compute which trending events the user organizes for badge display
        Long userId = extractUserId(session);
        if (userId != null && trending != null && !trending.isEmpty()) {
            var ids = trending.stream().map(EventModel::getEventId).filter(java.util.Objects::nonNull).toList();
            var organisedIds = service.findOrganizedEventIds(userId, ids);
            model.addAttribute("organisedEventIds", new java.util.HashSet<>(organisedIds));
        }
        // Map eventId -> ClubModel for landing footer club display
        Map<Integer, ClubModel> eventClubs = new HashMap<>();
        for (var e : trending) {
            if (e != null && e.getEventId() != null) {
                var club = service.getPrimaryClubForEvent(e.getEventId());
                if (club != null) eventClubs.put(e.getEventId(), club);
            }
        }
        model.addAttribute("eventClubs", eventClubs);
        return "landing/landing";
    }


    /**
     * Handles GET request to list and search events.
     * Supports filtering by query, category, price, and dates.
     * @param q Optional search query
     * @param category Optional category filter
     * @param price Optional price filter
     * @param dates Optional date filter
     * @param userId Optional user ID (uses session if not provided)
     * @param model Model for view attributes
     * @param session HTTP session for user authentication
     * @return View name for event list
     */
    @GetMapping({"/events"})
public String listEvents(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String price,
        @RequestParam(required = false) String dates,
        @RequestParam(required = false) Integer userId,
        Model model,
        HttpSession session) {

    // Use session userId if not provided (same as your current logic)
    Integer resolvedUserId = userId;
    if (resolvedUserId == null) {
        Object sessionUserId = session.getAttribute("userId");
        if (sessionUserId instanceof Integer i) {
            resolvedUserId = i;
        } else if (sessionUserId instanceof Long l) {
            resolvedUserId = Math.toIntExact(l);
        } else if (sessionUserId instanceof String s) {
            try { resolvedUserId = Integer.valueOf(s); } catch (NumberFormatException ignore) {}
        }
    }

    // highlighted (used on the non-search page)
    var highlighted = service.getHighlightedEvents(resolvedUserId, 5);
    model.addAttribute("highlighted", highlighted != null ? highlighted : List.of());
    model.addAttribute("searchContext", "events");

    // the standard search grid
    var events = service.searchEvents(q, category, price, dates);
    // If logged in, move organiser events to the top and expose set for badge display
    if (resolvedUserId != null && events != null && !events.isEmpty()) {
        var ids = events.stream().map(EventModel::getEventId).filter(java.util.Objects::nonNull).toList();
        var organisedIds = service.findOrganizedEventIds(resolvedUserId.longValue(), ids);
        java.util.Set<Integer> organisedSet = new java.util.HashSet<>(organisedIds);
        events.sort((a,b)->{
            boolean ao = a != null && a.getEventId()!=null && organisedSet.contains(a.getEventId());
            boolean bo = b != null && b.getEventId()!=null && organisedSet.contains(b.getEventId());
            if (ao==bo) return 0; return ao? -1: 1;
        });
        model.addAttribute("organisedEventIds", organisedSet);
    }
    model.addAttribute("events", events);
    // map each event to its primary club for footer display
    Map<Integer, ClubModel> eventClubs = new HashMap<>();
    for (var e : events) {
        if (e != null && e.getEventId() != null) {
            var club = service.getPrimaryClubForEvent(e.getEventId());
            if (club != null) eventClubs.put(e.getEventId(), club);
        }
    }
    model.addAttribute("eventClubs", eventClubs);

    // keep the form filled
    model.addAttribute("q", q);
    model.addAttribute("category", category);
    model.addAttribute("price", price);
    model.addAttribute("dates", dates);

    // Single view for both default and filtered results to align with tests
    return "event/event";
}



    /**
     * Handles GET request to show details for a specific event.
     * Sets RSVP status and prepares sharing information.
     * @param id Event ID
     * @param model Model for view attributes
     * @param request HTTP servlet request (for building share URL)
     * @param session HTTP session for user authentication
     * @return View name for event detail
     */
    @GetMapping("/events/{id}")
    public String eventDetail(@PathVariable int id, Model model, HttpServletRequest request, HttpSession session) {
        var vm = service.getEventDetail(id);

        // Set userRsvped if user is logged in
        Object userIdObj = session.getAttribute("userId");
        Long userId = null;
        if (userIdObj instanceof Long l) userId = l;
        else if (userIdObj instanceof Integer i) userId = i.longValue();
        else if (userIdObj instanceof String s) {
            try { userId = Long.valueOf(s); } catch (NumberFormatException ignore) {}
        }
    if (userId != null) {
            boolean rsvped = rsvpService.isRsvp(userId, id);
            if (vm.getEvent() != null) {
                vm.getEvent().setUserRsvped(rsvped);
            }
        }

        model.addAttribute("vm", vm);
    // Organizer flag for UI controls
    boolean isOrg = (userId != null) && service.isOrganizerForEvent(userId, id);
    model.addAttribute("isOrganizer", isOrg);

        // share text + url
        String url = ServletUriComponentsBuilder.fromRequestUri(request).build().toUriString();
        var e = vm.getEvent();
        String when = e.getDate() != null
                ? e.getDate().format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy h:mm a"))
                : "";
        String where = (e.getLocation() != null && !e.getLocation().isBlank()) ? " at " + e.getLocation() : "";
        String shareText = "Check out \"" + e.getName() + "\" on " + when + where + " — " + url;

        model.addAttribute("shareUrl", url);
        model.addAttribute("shareText", shareText);
        model.addAttribute("shareUrlEnc", URLEncoder.encode(url, StandardCharsets.UTF_8));
        model.addAttribute("shareTextEnc", URLEncoder.encode(shareText, StandardCharsets.UTF_8));
        model.addAttribute("searchContext", "events");
        // Predefined tags for edit modal (organiser can only choose existing tags)
        try {
            var allTags = tagService.getAllForNavbar();
            model.addAttribute("allTags", allTags != null ? allTags : java.util.List.of());
        } catch (Exception ignore) {
            model.addAttribute("allTags", java.util.List.of());
        }
        return "event/detail";
    }


    /**
     * API endpoint to suggest events for autocomplete/search.
     * @param q Search query string
     * @return List of event suggestions as DTOs
     */
    @GetMapping(value = "/api/events/suggest", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<EventSuggestDTO> suggest(@org.springframework.web.bind.annotation.RequestParam("q") String q) {
        return service.searchEvents(q, 6).stream().map(EventSuggestDTO::from).toList();
    }

    /**
     * Organizer-only: Edit event details
     */
    @PostMapping("/events/{id}/edit")
    public String editEvent(@PathVariable int id,
                            @RequestParam String name,
                            @RequestParam(required = false) String description,
                            @RequestParam String date,
                            @RequestParam String location,
                            @RequestParam Integer capacity,
                            @RequestParam(required = false) BigDecimal price,
                            @RequestParam(name = "imageUrl", required = false) String imageUrl,
                            @RequestParam(name = "tags", required = false) List<String> tags,
                            HttpSession session,
                            RedirectAttributes ra) {
        Long userId = extractUserId(session);
        if (userId == null) return "redirect:/login";
        LocalDateTime dt = null;
        try {
            dt = LocalDateTime.parse(date);
        } catch (DateTimeParseException ignore) {}
    // Validate location (non-blank, reasonable length)
    if (location != null) location = location.trim();
    if (location == null || location.isBlank() || location.length() > 200) {
            ra.addFlashAttribute("error", "Invalid location. Please enter a location up to 200 characters.");
            return "redirect:/events/" + id;
        }
        // Validate required numeric fields
        if (capacity == null || capacity < 0) {
            ra.addFlashAttribute("error", "Capacity must be zero or greater.");
            return "redirect:/events/" + id;
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            ra.addFlashAttribute("error", "Price is required and must be zero or more.");
            return "redirect:/events/" + id;
        }
        // Validate against Address provider
        boolean validGeo = false;
        try { validGeo = locationValidationService.isValidLocation(location); } catch (Exception ignore) {}
        if (!validGeo) {
            ra.addFlashAttribute("error", "Please enter a valid place or address.");
            return "redirect:/events/" + id;
        }
    boolean ok = service.updateEventDetails(userId, id, name, description, dt, location, capacity, price);
    // Tags are mandatory when editing: require at least one
    List<String> clean = (tags == null) ? java.util.List.of() : tags.stream()
        .filter(java.util.Objects::nonNull)
        .map(String::trim)
        .filter(s -> !s.isEmpty())
        .distinct()
        .toList();
    if (clean.isEmpty()) {
        ra.addFlashAttribute("error", "Please select at least one tag.");
        return "redirect:/events/" + id;
    }
    // Replace tags using only predefined tags (ignore unknowns downstream)
    service.replaceEventTags(userId, id, clean);
    ra.addFlashAttribute("message",
        ok ? "Event updated successfully." : "You are not authorized to edit this event.");
        return "redirect:/events/" + id;
    }

    /** Organizer-only: Delete event (soft) */
    @PostMapping("/events/{id}/delete")
    public String deleteEvent(@PathVariable int id, HttpSession session, RedirectAttributes ra) {
        Long userId = extractUserId(session);
        if (userId == null) return "redirect:/login";
    boolean ok = service.deleteEvent(userId, id);
    ra.addFlashAttribute("message", ok ? "Event deleted." : "You are not authorized to delete this event.");
        return ok ? "redirect:/events" : ("redirect:/events/" + id);
    }

    private static Long extractUserId(HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj instanceof Long l) return l;
        if (userIdObj instanceof Integer i) return i.longValue();
        if (userIdObj instanceof String s) {
            try { return Long.valueOf(s); } catch (NumberFormatException ignore) {}
        }
        return null;
    }


    /**
     * Handles GET request for the tickets page.
     * Shows upcoming and past events for the current user.
     * @param model Model for view attributes
     * @param session HTTP session for user authentication
     * @return View name for tickets page
     */
    @GetMapping("/tickets")
    public String ticketPage(Model model, HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        Long userId = null;
        if (userIdObj instanceof Long l) userId = l;
        else if (userIdObj instanceof Integer i) userId = i.longValue();
        else if (userIdObj instanceof String s) {
            try { userId = Long.valueOf(s); } catch (NumberFormatException ignore) {}
        }

        List<EventModel> upcomingEvents = List.of();
        List<EventModel> pastEvents = List.of();
        if (userId != null) {
            upcomingEvents = service.getUpcomingEventsForUser(userId);
            pastEvents = service.getPastEventsForUser(userId);
        }
        model.addAttribute("upcomingEvents", upcomingEvents);
        model.addAttribute("pastEvents", pastEvents);
        return "event/tickets";
    }

    /** Streams the event image from DB, if present. */
    @GetMapping("/events/{id}/image")
    public ResponseEntity<?> getEventImage(@PathVariable int id) {
        var img = service.fetchEventImage(id);
        if (img == null || img.data() == null || img.data().length == 0) {
            return ResponseEntity.notFound().build();
        }
        ByteArrayResource body = new ByteArrayResource(img.data());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, img.contentType() != null ? img.contentType() : "application/octet-stream")
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600")
                .body(body);
    }

    /** Organizer-only: Download attendee list as CSV. */
    @GetMapping(value = "/events/{id}/attendees.csv")
    public ResponseEntity<?> downloadAttendeesCsv(@PathVariable int id, HttpSession session) {
        Long userId = extractUserId(session);
        byte[] csv = service.exportAttendeesCsv(userId, id);
        if (csv == null) return ResponseEntity.status(403).build();
        String filename = "event-" + id + "-attendees.csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .header(HttpHeaders.CONTENT_TYPE, "text/csv; charset=UTF-8")
                .body(csv);
    }

    @GetMapping("/gallery")
    public String showGallery(Model model, HttpSession session) {

        // Event info
        String eventName = "Professional Baking Workshop";
        String eventDate = "Friday, 12 September 2025";

        // Add to model
        model.addAttribute("eventName", eventName);
        model.addAttribute("eventDate", eventDate);

        List<String> imageFiles = List.of(
        "cooking_1.jpg",
        "cooking_2.jpg",
        "cooking_3.jpg",
        "cooking_4.jpg",
        "cooking_11.jpg",
        "cooking_12.jpg",
        "cooking_13.jpg"
        );

        // Dummy comments
        List<GalleryComment> comments = List.of(
            new GalleryComment("clown.png", "Alice Wonderland", "Loved this event!", 3),
            new GalleryComment("deer.png", "Bob James", "Had a great time", 4),
            new GalleryComment("bear.png", "Charlie Brown", "Looking forward to next year", 5)
        );

        model.addAttribute("images", imageFiles);
        model.addAttribute("comments", comments);

        return "event/gallery"; // gallery.html in templates
    }

   @GetMapping("/calendar")
    public String showCalendar(Model model, HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        Long userId = null;
        if (userIdObj instanceof Long l) userId = l;
        else if (userIdObj instanceof Integer i) userId = i.longValue();
        else if (userIdObj instanceof String s) {
            try { userId = Long.valueOf(s); } catch (NumberFormatException ignore) {}
        }

        List<EventModel> events = List.of();
        if (userId != null) {
            // Combine upcoming + past
            List<EventModel> upcoming = service.getUpcomingEventsForUser(userId);
            List<EventModel> past = service.getPastEventsForUser(userId);
            events = new ArrayList<>();
            events.addAll(upcoming);
            events.addAll(past);
        }

        model.addAttribute("events", events);
        return "event/calendar"; // points to calendar.html
    }


}

