package au.edu.rmit.sept.webapp.event.controllers;

import au.edu.rmit.sept.webapp.event.services.EventService;
import jakarta.servlet.http.HttpServletRequest;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.net.URLEncoder;
import java.time.format.DateTimeFormatter;
import java.util.List;

// Event controller returns events to event homepage.
@Controller
public class EventController {

    // Initialize event service
    private final EventService service;
    public EventController(EventService service) {
        this.service = service;

    }

    // Page event
    @GetMapping("/")
    
    // List all the events
    public String listEvents(Model model) {
        List<EventModel> events = service.getAllEvents();
        model.addAttribute("events", events);
        return "event/event";
    }

    @GetMapping("/events/{id}")
    public String eventDetail(@PathVariable int id, Model model, HttpServletRequest request) {
        var vm = service.getEventDetail(id);
        model.addAttribute("vm", vm);

        // Current page URL
        String url = ServletUriComponentsBuilder.fromRequestUri(request).build().toUriString();

        // Prefilled message text (simple, readable)
        var e = vm.getEvent();
        String when = e.getDate() != null
                ? e.getDate().format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy h:mm a"))
                : "";
        String where = (e.getLocation() != null && !e.getLocation().isBlank())
                ? " at " + e.getLocation()
                : "";
        String shareText = "Check out \"" + e.getName() + "\" on " + when + where + " — " + url;

        // Encoded for query params
        model.addAttribute("shareUrl", url);
        model.addAttribute("shareText", shareText);
        model.addAttribute("shareUrlEnc", URLEncoder.encode(url, StandardCharsets.UTF_8));
        model.addAttribute("shareTextEnc", URLEncoder.encode(shareText, StandardCharsets.UTF_8));

        return "event/detail";
    }

    

}


