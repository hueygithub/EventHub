package au.edu.rmit.sept.webapp.event.controllers;

import au.edu.rmit.sept.webapp.event.services.EventService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class ProfileController {

    private final EventService eventService;

    public ProfileController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping("/profile")
    public String profilePage(
            @RequestParam(name = "tab", defaultValue = "overview") String tab,
            HttpSession session,
            Model model) {

        // ---- resolve user from session (same pattern as EventController) ----
        // If you store these differently, tweak names accordingly.
        Long sessionUserId = (Long) session.getAttribute("userId");
        Integer userId = (sessionUserId != null) ? sessionUserId.intValue() : null;

        String userName  = (String) session.getAttribute("userName");
        String userImage = (String) session.getAttribute("userImage");

        // navbar + tabs
        model.addAttribute("currentUserName", userName != null ? userName : "User");
        model.addAttribute("currentUserImage", userImage);  // may be null -> template falls back
        model.addAttribute("searchContext", "events");
        model.addAttribute("tab", tab);

        // ---- overview data (temporary wiring using existing EventService) ----
        if ("overview".equals(tab)) {
            // TODO: replace these with real queries when Club/Badge/Notification services exist
            model.addAttribute("userTags", List.of("Tech", "Music", "Outdoors")); // demo pills
            model.addAttribute("badges", List.of());                              // empty -> shows 'No badges yet'

            // Use something that exists today so page renders.
            // You can swap to "events joined by user" once you implement it.
            model.addAttribute("currentEvents", eventService.getTrendingEvents(6));
            model.addAttribute("pastEvents", List.of());                          // empty for now
            model.addAttribute("clubs", List.of());                               // empty for now
        }

        // ---- notifications tab (empty for now) ----
        if ("notifications".equals(tab)) {
            model.addAttribute("notifications", List.of());
        }

        return "user/profile"; // templates/user/profile.html
    }
}
