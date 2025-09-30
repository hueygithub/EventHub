package au.edu.rmit.sept.webapp.search.controllers;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.services.ClubService;
import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.services.EventService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class SearchController {

    private final ClubService clubService;
    private final EventService eventService;

    public SearchController(ClubService clubService, EventService eventService) {
        this.clubService = clubService;
        this.eventService = eventService;
    }

    @GetMapping("/search")
    public String search(@RequestParam(value = "q", required = false) String q,
                         @RequestParam(value = "category", required = false) String category,
                         @RequestParam(value = "price", required = false) String price,
                         @RequestParam(value = "dates", required = false) String dates,
                         Model model) {
        List<EventModel> events = eventService.searchEvents(q, category, price, dates);
        List<ClubModel> clubs = clubService.searchClubs(q, category);
        model.addAttribute("q", q);
        model.addAttribute("category", category);
        model.addAttribute("price", price);
        model.addAttribute("dates", dates);
        model.addAttribute("events", events);
        model.addAttribute("clubs", clubs);
        model.addAttribute("searchContext", "mixed");
        // New flag: did the initial search (without filters) have events?
        boolean hasInitialEvents = !eventService.searchEvents(q, null, null, null).isEmpty();
        model.addAttribute("hadEventsInitially", hasInitialEvents);
        return "search/search";
    }
}
