

/**
 * Controller for handling event-related web requests, including listing, searching,
 * viewing details, RSVPing/un-RSVPing, and ticket management for events.
 * Maps to /events endpoints and provides API for event suggestions.
 */
package au.edu.rmit.sept.webapp.event.controllers;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import au.edu.rmit.sept.webapp.event.models.EventSuggestDTO;
import au.edu.rmit.sept.webapp.event.services.EventService;
import au.edu.rmit.sept.webapp.event.services.RsvpService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Controller
public class EventController {

    private final EventService service;
    private final RsvpService rsvpService;


    /**
     * Constructs an EventController with required services.
     * @param service EventService for event operations
     * @param rsvpService RsvpService for RSVP operations
     */
    public EventController(EventService service, RsvpService rsvpService) {
        this.service = service;
        this.rsvpService = rsvpService;
    }

    /**
     * Handles POST request to un-RSVP the current user from an event.
     * @param id Event ID
     * @param session HTTP session for user authentication
     * @return Redirect to profile overview
     */
    @PostMapping("/events/{id}/unrsvp")
    public String unrsvpEvent(@PathVariable int id, HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        Long userId = null;
        if (userIdObj instanceof Long l) userId = l;
        else if (userIdObj instanceof Integer i) userId = i.longValue();
        else if (userIdObj instanceof String s) {
            try { userId = Long.valueOf(s); } catch (NumberFormatException ignore) {}
        }
        if (userId != null) {
            rsvpService.cancelRsvp(userId, id);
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
    public String landing(Model model) {
        model.addAttribute("trending", service.getTrendingEvents(9));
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
    model.addAttribute("events", events);

    // keep the form filled
    model.addAttribute("q", q);
    model.addAttribute("category", category);
    model.addAttribute("price", price);
    model.addAttribute("dates", dates);

    // decide which view to render:
    // - any query/filter -> event/search.html (no carousel, shows filters)
    // - none -> event/event.html (your original page with carousel)
    boolean hasSearch =
            (q != null && !q.isBlank())
         || (category != null && !category.isBlank())
         || (price != null && !price.isBlank())
         || (dates != null && !dates.isBlank());

    return hasSearch ? "event/search" : "event/event";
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
}
