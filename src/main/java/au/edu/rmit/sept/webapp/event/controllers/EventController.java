
package au.edu.rmit.sept.webapp.event.controllers;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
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

    public EventController(EventService service, RsvpService rsvpService) {
        this.service = service;
        this.rsvpService = rsvpService;
    }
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

    // landing page at "/"
    @GetMapping("/")
    public String landing(Model model) {
        model.addAttribute("trending", service.getTrendingEvents(9));
        return "landing/landing";
    }

    // list + search 
    @GetMapping({"/events"})
    public String listEvents(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String price,
            @RequestParam(required = false) String dates,
            @RequestParam(required = false) Integer userId,
            Model model,
            HttpSession session) {

        // Use session userId if not provided
        // Use session userId if not provided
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

        // allow null for guests; service must tolerate it
        var highlighted = service.getHighlightedEvents(resolvedUserId, 5);
        model.addAttribute("highlighted", highlighted != null ? highlighted : List.of());

        

        // highlighted first (top of page)
        model.addAttribute("highlighted", service.getHighlightedEvents(userId, 5));
        model.addAttribute("searchContext", "events");

        // the standard search grid below
        var events = service.searchEvents(q, category, price, dates);
        model.addAttribute("events", events);

        // keep the form filled
        model.addAttribute("q", q);
        model.addAttribute("category", category);
        model.addAttribute("price", price);
        model.addAttribute("dates", dates);
        return "event/event";
    }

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

    @GetMapping(value = "/api/events/suggest", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<EventSuggestDTO> suggest(@org.springframework.web.bind.annotation.RequestParam("q") String q) {
        return service.searchEvents(q, 6).stream().map(EventSuggestDTO::from).toList();
    }

    @GetMapping("/tickets")
    public String ticketPage(Model model) {
        // TEMP DUMMY DATA
        List<Map<String, Object>> upcomingEvents = new ArrayList<>();

        Map<String, Object> e1 = new HashMap<>();
        e1.put("name", "Spring Festival 2025");
        e1.put("ticketType", "Member Concession x 2");
        e1.put("dateTime", "Saturday, 21 September 2025, 6:00 PM - 9:00 PM");
        e1.put("location", "RMIT City Campus, Building 80");
        e1.put("image", "/images/city.jpg");
        e1.put("qrCode", "/images/qr_code.svg");
        upcomingEvents.add(e1);

        Map<String, Object> e2 = new HashMap<>();
        e2.put("name", "Tech Club Hackathon");
        e2.put("ticketType", "General Admission x 1");
        e2.put("dateTime", "Monday, 30 September 2025, 9:00 AM - 6:00 PM");
        e2.put("location", "Innovation Hub, Building 12");
        e2.put("image", "/images/city.jpg");
        e2.put("qrCode", "/images/qr_code.svg");
        upcomingEvents.add(e2);

        // Dummy Past Events
        List<Map<String, Object>> pastEvents = new ArrayList<>();

        Map<String, Object> p1 = new HashMap<>();
        p1.put("name", "Winter Networking Night");
        p1.put("dateTime", "Friday, 5 July 2025, 7:00 PM - 10:00 PM");
        p1.put("location", "Building 16, Level 7 Rooftop");
        p1.put("image", "/images/city.jpg");
        pastEvents.add(p1);

        Map<String, Object> p2 = new HashMap<>();
        p2.put("name", "Cultural Food Fair");
        p2.put("dateTime", "Wednesday, 12 June 2025, 12:00 PM - 3:00 PM");
        p2.put("location", "Student Lawn, RMIT");
        p2.put("image", "/images/city.jpg");
        pastEvents.add(p2);

        // Add to model
        model.addAttribute("upcomingEvents", upcomingEvents);
        model.addAttribute("pastEvents", pastEvents);

        return "event/tickets";
    }
}
