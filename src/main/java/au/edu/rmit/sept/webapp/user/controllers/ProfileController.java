
/**
 * Controller for handling user profile page requests.
 * Displays user overview, badges, events, clubs, and notifications.
 */
package au.edu.rmit.sept.webapp.user.controllers;

import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import au.edu.rmit.sept.webapp.club.repositories.ClubRepository;
import au.edu.rmit.sept.webapp.user.repositories.BadgeRepository;
<<<<<<< HEAD
import au.edu.rmit.sept.webapp.common.repositories.TagRepository;
import au.edu.rmit.sept.webapp.event.services.RsvpService;
import au.edu.rmit.sept.webapp.user.services.UserService;

import jakarta.servlet.http.HttpSession;
=======
import au.edu.rmit.sept.webapp.user.repositories.TagRepository;
import au.edu.rmit.sept.webapp.user.repositories.NotificationRepository;
import au.edu.rmit.sept.webapp.event.services.RsvpService;
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
<<<<<<< HEAD
import org.springframework.web.bind.annotation.PostMapping;
=======
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RequestHeader;
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class ProfileController {

    private final EventRepository eventRepo;
    private final BadgeRepository badgeRepo;
    private final ClubRepository clubRepo;
    private final TagRepository tagRepo;
<<<<<<< HEAD
    private final RsvpService rsvpService;
    private final UserService userService;
=======
    private final RsvpService rsvpService; // <-- add
    private final NotificationRepository notificationRepo;
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45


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
<<<<<<< HEAD
                             UserService userService) {
                             RsvpService rsvpService) {
=======
                             NotificationRepository notificationRepo) {
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
        this.eventRepo = eventRepo;
        this.badgeRepo = badgeRepo;
        this.clubRepo = clubRepo;
        this.tagRepo  = tagRepo;
        this.rsvpService = rsvpService;
<<<<<<< HEAD
        this.userService = userService;
=======
        this.notificationRepo = notificationRepo;
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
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

<<<<<<< HEAD
        // Show ALL clubs where this user is an organizer
        // Expected shape: List<Map<String,Object>> with keys: clubId (Long/Integer), name (String)
        model.addAttribute("organizerClubs", userService.findOrganizerClubs(userId));

        if ("overview".equals(tab)) {
            // Fetch user tags and badges
            var userTags = tagRepo.findNamesByUserId(userId);
            model.addAttribute("userTags", userTags != null ? userTags : List.of());
            model.addAttribute("badges",   badgeRepo.findByUserId(userId));
=======
        // Always fetch user tags for all tabs
        var userTags = tagRepo.findNamesByUserId(userId);
        model.addAttribute("userTags", userTags != null ? userTags : List.of());

    // Add notification count for tab badge
    int notificationCount = notificationRepo.countByUser(userId);
    model.addAttribute("notificationCount", notificationCount);

    // Add only clubs user can request organiser role for (exclude already organiser or pending)
    model.addAttribute("allClubs", clubRepo.findActiveClubsUserNotOrganizer(userId));

        if ("overview".equals(tab)) {
            model.addAttribute("badges", badgeRepo.findByUserId(userId));
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45

            var currentEvents = eventRepo.findUpcomingForUser(userId);
<<<<<<< HEAD
            List<Integer> rsvpedIds = rsvpService.findEventIdsByUser(userId);
            if (currentEvents != null) {
                for (var e : currentEvents) {
                    Integer eid = e.getEventId();
                    e.setUserRsvped(rsvpedIds != null && eid != null && rsvpedIds.contains(eid));
=======
            List<Integer> rsvpedIds = rsvpService.findEventIdsByUser(userId); // List<Integer>
            if (currentEvents != null && rsvpedIds != null) {
                for (var event : currentEvents) {
                    Integer eid = event.getEventId();
                    event.setUserRsvped(eid != null && rsvpedIds.contains(eid));
                }
            }
            // Guarantee userRsvped is never null (defensive)
            if (currentEvents != null) {
                for (var event : currentEvents) {
                    if (event.getUserRsvped() == null) {
                        event.setUserRsvped(false);
                    }
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
                }
            }
            model.addAttribute("currentEvents", currentEvents);
            model.addAttribute("pastEvents",    eventRepo.findPastForUser(userId));

            // Clubs (for grid) + “member” clubs for promotion dropdown
            model.addAttribute("clubs",     clubRepo.findClubsForUser(userId));
            model.addAttribute("yourClubs", userService.findMemberClubs(userId));
        } else if ("notifications".equals(tab)) {
            var notifs = notificationRepo.listByUser(userId);
            model.addAttribute("notifications", notifs != null ? notifs : List.of());
        }

        return "user/profile";
    }

<<<<<<< HEAD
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
=======
    /**
     * POST: acknowledge (delete) a notification for the current user.
     * After success, instruct HTMX to redirect to the overview tab.
     */
    @PostMapping("/profile/notifications/{id}/ack")
    public Object acknowledgeNotification(@PathVariable("id") int notificationId,
                                          HttpSession session,
                                          @RequestHeader(value = "HX-Request", required = false) String hxRequest) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return "redirect:/login";
        }
        int updated = notificationRepo.acknowledge(userId, notificationId);
        if (updated > 0) {
            // If HTMX request, return 204 + HX-Redirect; else standard redirect
            if (hxRequest != null) {
                return ResponseEntity.noContent()
                    .header("HX-Trigger", "notifications-updated")
                    .header("HX-Redirect", "/profile?tab=overview")
                    .build();
            }
            return "redirect:/profile?tab=overview"; // normal form submission
        }
        // Not found: HTMX -> 404 with trigger; normal -> redirect back to notifications tab
        if (hxRequest != null) {
            return ResponseEntity.status(404)
                .header("HX-Trigger", "notifications-updated")
                .body("Not Found");
        }
        return "redirect:/profile?tab=notifications";
    }

    /**
     * GET: returns the current user's notification count as plain text.
     * Useful for lightweight polling or HTMX triggers.
     */
    @GetMapping("/profile/notifications/count")
    @ResponseBody
    public String getNotificationCount(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return "0";
        return String.valueOf(notificationRepo.countByUser(userId));
    }
}
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
