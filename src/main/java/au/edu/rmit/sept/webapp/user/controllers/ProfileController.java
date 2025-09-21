
/**
 * Controller for handling user profile page requests.
 * Displays user overview, badges, events, clubs, and notifications.
 */
package au.edu.rmit.sept.webapp.user.controllers;

import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import au.edu.rmit.sept.webapp.club.repositories.ClubRepository;
import au.edu.rmit.sept.webapp.user.repositories.BadgeRepository;
import au.edu.rmit.sept.webapp.common.repositories.TagRepository;
import au.edu.rmit.sept.webapp.event.services.RsvpService;
import au.edu.rmit.sept.webapp.user.services.UserService;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class ProfileController {

    private final EventRepository eventRepo;
    private final BadgeRepository badgeRepo;
    private final ClubRepository clubRepo;
    private final TagRepository tagRepo;
    private final RsvpService rsvpService;
    private final UserService userService;


    /**
     * Constructs a ProfileController with all required repositories and services.
     * @param eventRepo EventRepository for event data
     * @param badgeRepo BadgeRepository for user badges
     * @param clubRepo ClubRepository for user clubs
     * @param tagRepo TagRepository for user tags
     * @param rsvpService RsvpService for RSVP operations
     */
    public ProfileController(EventRepository eventRepo,
                             BadgeRepository badgeRepo,
                             ClubRepository clubRepo,
                             TagRepository tagRepo,
                             RsvpService rsvpService,
                             UserService userService) {
                             RsvpService rsvpService) {
        this.eventRepo = eventRepo;
        this.badgeRepo = badgeRepo;
        this.clubRepo = clubRepo;
        this.tagRepo  = tagRepo;
        this.rsvpService = rsvpService;
        this.userService = userService;
    }


    /**
     * Handles GET requests for the user profile page.
     * Populates the model with user info, events, badges, clubs, and notifications.
     * @param tab The selected tab (overview or notifications)
     * @param session HttpSession for user authentication and info
     * @param model Spring Model for passing data to the view
     * @return The Thymeleaf template for the profile page or redirect to login
     */
    @GetMapping("/profile")
    public String profilePage(@RequestParam(name = "tab", defaultValue = "overview") String tab,
                              HttpSession session,
                              Model model) {

        Long userId   = (Long) session.getAttribute("userId");
        String name   = (String) session.getAttribute("userName");
        String avatar = (String) session.getAttribute("userImage");
        if (userId == null) return "redirect:/login";

        model.addAttribute("currentUserName",  name);
        model.addAttribute("currentUserImage", avatar);
        model.addAttribute("tab", tab);

        // Show ALL clubs where this user is an organizer
        // Expected shape: List<Map<String,Object>> with keys: clubId (Long/Integer), name (String)
        model.addAttribute("organizerClubs", userService.findOrganizerClubs(userId));

        if ("overview".equals(tab)) {
            // Fetch user tags and badges
            var userTags = tagRepo.findNamesByUserId(userId);
            model.addAttribute("userTags", userTags != null ? userTags : List.of());
            model.addAttribute("badges",   badgeRepo.findByUserId(userId));

            var currentEvents = eventRepo.findUpcomingForUser(userId);
            List<Integer> rsvpedIds = rsvpService.findEventIdsByUser(userId);
            if (currentEvents != null) {
                for (var e : currentEvents) {
                    Integer eid = e.getEventId();
                    e.setUserRsvped(rsvpedIds != null && eid != null && rsvpedIds.contains(eid));
                }
            }
            model.addAttribute("currentEvents", currentEvents);
            model.addAttribute("pastEvents",    eventRepo.findPastForUser(userId));

            // Clubs (for grid) + “member” clubs for promotion dropdown
            model.addAttribute("clubs",     clubRepo.findClubsForUser(userId));
            model.addAttribute("yourClubs", userService.findMemberClubs(userId));
        } else if ("notifications".equals(tab)) {
            // Placeholder for notifications (empty list)
            model.addAttribute("notifications", List.of());
        }

        return "user/profile";
    }

    @PostMapping("/profile/organizer")
    public String becomeOrganizer(@RequestParam("clubId") Integer clubId,
                                  HttpSession session,
                                  RedirectAttributes redirect) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return "redirect:/login";

        if (clubId == null) {
            redirect.addFlashAttribute("organizerError", "Please select a club.");
            return "redirect:/profile";
        }

        Long cid = clubId.longValue();
        String clubName = userService.findClubName(cid);
        if (clubName == null) {
            redirect.addFlashAttribute("organizerError", "Selected club was not found.");
            return "redirect:/profile";
        }

        String status = userService.getMembershipStatus(userId, cid);
        if (status == null) {
            redirect.addFlashAttribute("organizerError", "You must be a member of this club first.");
            return "redirect:/profile";
        }

        boolean ok = userService.setOrganizerRole(userId, cid); // idempotent
        if (!ok) {
            redirect.addFlashAttribute("organizerError", "Could not update role. Please try again.");
            return "redirect:/profile";
        }

        redirect.addFlashAttribute("organizerSuccess", "You are now an organizer of " + clubName + ".");
        return "redirect:/profile";
    }
}