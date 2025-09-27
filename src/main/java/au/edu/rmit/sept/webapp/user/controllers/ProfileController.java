
/**
 * Controller for handling user profile page requests.
 * Displays user overview, badges, events, clubs, and notifications.
 */
package au.edu.rmit.sept.webapp.user.controllers;

import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import au.edu.rmit.sept.webapp.club.repositories.ClubRepository;
import au.edu.rmit.sept.webapp.user.repositories.BadgeRepository;
import au.edu.rmit.sept.webapp.user.repositories.TagRepository;
import au.edu.rmit.sept.webapp.user.repositories.NotificationRepository;
import au.edu.rmit.sept.webapp.event.services.RsvpService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.servlet.http.HttpSession;

import java.util.List;

@Controller
public class ProfileController {

    private final EventRepository eventRepo;
    private final BadgeRepository badgeRepo;
    private final ClubRepository clubRepo;
    private final TagRepository tagRepo;
    private final RsvpService rsvpService; // <-- add
    private final NotificationRepository notificationRepo;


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
                             NotificationRepository notificationRepo) {
        this.eventRepo = eventRepo;
        this.badgeRepo = badgeRepo;
        this.clubRepo = clubRepo;
        this.tagRepo  = tagRepo;
        this.rsvpService = rsvpService;
        this.notificationRepo = notificationRepo;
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

        Long userId = (Long) session.getAttribute("userId");
        String userName  = (String) session.getAttribute("userName");
        String userImage = (String) session.getAttribute("userImage");

        if (userId == null) return "redirect:/login";

        model.addAttribute("currentUserName", userName);
        model.addAttribute("currentUserImage", userImage);
        model.addAttribute("tab", tab);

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

            // Get RSVP state for Upcoming Events
            var currentEvents = eventRepo.findUpcomingForUser(userId);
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
                }
            }
            model.addAttribute("currentEvents", currentEvents);
            model.addAttribute("pastEvents",    eventRepo.findPastForUser(userId));
            model.addAttribute("clubs",         clubRepo.findClubsForUser(userId));
        } else if ("notifications".equals(tab)) {
            var notifs = notificationRepo.listByUser(userId);
            model.addAttribute("notifications", notifs != null ? notifs : List.of());
        }

        return "user/profile"; // matches your template path
    }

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
    @PostMapping(value = "/profile/update", consumes = "multipart/form-data")
public String updateProfile(@RequestParam String name,
                            @RequestParam(required = false) String tags,
                            @RequestParam(required = false) org.springframework.web.multipart.MultipartFile avatar,
                            HttpSession session,
                            Model model) {

    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) return "redirect:/login";

    // --- Parse tags from the comma-separated input ---
    java.util.List<String> tagList = (tags == null || tags.isBlank())
            ? java.util.List.of()
            : java.util.Arrays.stream(tags.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .limit(8)
                .toList();

    // --- Persist (wire your own services here) ---
    // TODO: Update the user’s display name & image in DB
    // TODO: Replace user tags in DB
    // e.g. tagRepo.replaceAllForUser(userId, tagList);  // <- if you have something similar

    // --- Update session so UI reflects immediately ---
    session.setAttribute("userName", name);
    // If you handle avatar uploads, set session 'userImage' after storing the file:
    String userImage = (String) session.getAttribute("userImage");
    // TODO (optional): handle 'avatar' upload and set userImage

    // --- Rehydrate model for the fragment swap ---
    model.addAttribute("currentUserName", name);
    model.addAttribute("currentUserImage", userImage);
    model.addAttribute("userTags", tagList);

    // Return only the cover card fragment (see part B)
    return "user/profile :: coverCard";
                            }

}