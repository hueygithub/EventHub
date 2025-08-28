package au.edu.rmit.sept.webapp.event.controllers;

import au.edu.rmit.sept.webapp.event.services.EventService;
import au.edu.rmit.sept.webapp.event.models.Event;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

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
    @GetMapping("/event")
    
    // List all the events
    public String listEvents(Model model) {
        List<Event> events = service.getAllEvents();
        model.addAttribute("events", events);
        return "event/event";
    }
}


