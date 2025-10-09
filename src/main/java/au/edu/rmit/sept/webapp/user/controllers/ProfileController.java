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
import au.edu.rmit.sept.webapp.user.repositories.UserRepository;
import au.edu.rmit.sept.webapp.user.support.AvatarCatalog;   
import au.edu.rmit.sept.webapp.club.models.ClubModel;

import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@Controller
public class ProfileController {

    private final EventRepository eventRepo;
    private final BadgeRepository badgeRepo;
    private final ClubRepository clubRepo;
    private final TagRepository tagRepo;
    private final RsvpService rsvpService;
    private final NotificationRepository notificationRepo;
    private final UserRepository userRepo;
    private final AvatarCatalog avatarCatalog;
    @Autowired private TagRepository tagRepository;

    public ProfileController(EventRepository eventRepo,
                             BadgeRepository badgeRepo,
                             ClubRepository clubRepo,
                             TagRepository tagRepo,
                             RsvpService rsvpService,
                             NotificationRepository notificationRepo,
                             UserRepository userRepo,
                             AvatarCatalog avatarCatalog) {     // <-- NEW
        this.eventRepo = eventRepo;
        this.badgeRepo = badgeRepo;
        this.clubRepo = clubRepo;
        this.tagRepo  = tagRepo;
        this.rsvpService = rsvpService;
        this.notificationRepo = notificationRepo;
        this.userRepo = userRepo;
        this.avatarCatalog = avatarCatalog;                     // <-- NEW
    }

    // ----- Helpers -----
    private Long requireUserId(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) throw new IllegalStateException("No user in session");
        return userId;
    }

    // Make preset avatars available to the modal on every render
    @ModelAttribute("avatars")                                   // <-- NEW
    public List<String> avatars() {
        return avatarCatalog.all();
    }

    private void hydrateOrganizerFlags(Model model, long userId) {
        boolean hasRole = clubRepo.userHasAnyOrganizerRole(userId);
        model.addAttribute("isOrganizer", hasRole);
        model.addAttribute("organizerClubCount", hasRole ? 1 : 0); // optional
    }

    // ----- Pages -----

    @GetMapping("/profile")
    public String profilePage(@RequestParam(name = "tab", defaultValue = "overview") String tab,
                              HttpSession session,
                              Model model) {

        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return "redirect:/login";

        String userName  = (String) session.getAttribute("userName");
        String userImage = (String) session.getAttribute("userImage");

        model.addAttribute("currentUserName", userName);
        model.addAttribute("currentUserImage", userImage);
        model.addAttribute("allTags", tagRepository.findAll());
        model.addAttribute("tab", tab);

        hydrateOrganizerFlags(model, userId);

        // Always fetch user tags for all tabs
        var userTags = tagRepo.findNamesByUserId(userId);
        model.addAttribute("userTags", userTags != null ? userTags : List.of());

        // notification count for the tab badge
        int notificationCount = notificationRepo.countByUser(userId);
        model.addAttribute("notificationCount", notificationCount);

        // needed by the "Become an Organizer" modal which lives inside the cover fragment
        model.addAttribute("allClubs", clubRepo.findActiveClubsUserNotOrganizer(userId));

        if ("overview".equals(tab)) {
            model.addAttribute("badges", badgeRepo.findByUserId(userId));

            var currentEvents = eventRepo.findUpcomingForUser(userId);
            List<Integer> rsvpedIds = rsvpService.findEventIdsByUser(userId);
            if (currentEvents != null && rsvpedIds != null) {
                for (var event : currentEvents) {
                    Integer eid = event.getEventId();
                    event.setUserRsvped(eid != null && rsvpedIds.contains(eid));
                }
            }
            if (currentEvents != null) {
                for (var event : currentEvents) {
                    if (event.getUserRsvped() == null) event.setUserRsvped(false);
                }
            }
            model.addAttribute("currentEvents", currentEvents);
            model.addAttribute("pastEvents",    eventRepo.findPastForUser(userId));
            model.addAttribute("clubs",         clubRepo.findClubsForUser(userId));

        } else if ("notifications".equals(tab)) {
            var notifs = notificationRepo.listByUser(userId);
            model.addAttribute("notifications", notifs != null ? notifs : List.of());
        } else if ("organizer".equals(tab)) {
            if (!clubRepo.userHasAnyOrganizerRole(userId)) {
                return "redirect:/profile?tab=overview";
            }
            model.addAttribute("isOrganizer", true);

            var organizerClubs = clubRepo.findClubsForUser(userId).stream()
                .filter(au.edu.rmit.sept.webapp.club.models.ClubModel::isOrganizer)
                .toList();

            // events per club (key is Integer because your ClubID is Integer)
            var eventsByClub = new java.util.HashMap<Integer,
                java.util.List<au.edu.rmit.sept.webapp.event.models.EventModel>>();
            for (var c : organizerClubs) {
                eventsByClub.put(c.getClubId(),
                    eventRepo.findUpcomingEventsForClub(c.getClubId())); // keep your existing repo call
            }

            // member counts per club
            var memberCounts = new java.util.HashMap<Integer, Integer>();
            for (var c : organizerClubs) {
                memberCounts.put(c.getClubId(), clubRepo.countApprovedMembers(c.getClubId()));
            }

            model.addAttribute("organizerClubs", organizerClubs);
            model.addAttribute("eventsByClub", eventsByClub);
            model.addAttribute("memberCounts", memberCounts);
            model.addAttribute("eventTags",
                tagRepo.findAll().stream().map(t -> t.getName()).toList());
        }
        return "user/profile";
    }

    // ----- Notifications -----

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
            if (hxRequest != null) {
                return ResponseEntity.noContent()
                        .header("HX-Trigger", "notifications-updated")
                        .header("HX-Redirect", "/profile?tab=notifications")
                        .build();
            }
            return "redirect:/profile?tab=notifications";
        }
        if (hxRequest != null) {
            return ResponseEntity.status(404)
                    .header("HX-Trigger", "notifications-updated")
                    .body("Not Found");
        }
        return "redirect:/profile?tab=notifications";
    }

    @GetMapping("/profile/notifications/count")
    @ResponseBody
    public String getNotificationCount(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return "0";
        return String.valueOf(notificationRepo.countByUser(userId));
    }

    @PostMapping("/profile/notifications/{id}/delete")
    public Object deleteNotification(@PathVariable("id") int notificationId,
                                     HttpSession session,
                                     @RequestHeader(value = "HX-Request", required = false) String hxRequest) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return "redirect:/login";
        }
        int deleted = notificationRepo.delete(userId, notificationId);
        if (deleted > 0) {
            if (hxRequest != null) {
                return ResponseEntity.noContent()
                        .header("HX-Trigger", "notifications-updated")
                        .header("HX-Redirect", "/profile?tab=notifications")
                        .build();
            }
            return "redirect:/profile?tab=notifications";
        }
        if (hxRequest != null) {
            return ResponseEntity.status(404)
                    .header("HX-Trigger", "notifications-updated")
                    .body("Not Found");
        }
        return "redirect:/profile?tab=notifications";
    }

    // ----- Profile update (HTMX fragment return) -----
    @Transactional
    @PostMapping("/profile/update")
    public String updateProfile(@RequestParam("name") String name,
                                @RequestParam(value = "tags", required = false) String tags,
                                @RequestParam(value = "avatar", required = false) String avatar,
                                HttpSession session,
                                Model model, 
                                @RequestHeader(value = "HX-Request", required = false) String hxRequest) {

        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            model.addAttribute("error", "You must be logged in.");
            return (hxRequest != null) ? "user/profile :: coverCard" : "redirect:/login";
        }

        // 1) Update display name
        String cleanName = name == null ? "" : name.trim();
        if (!cleanName.isBlank()) {
            userRepo.updateDisplayName(userId, cleanName);
            session.setAttribute("userName", cleanName); // keep navbar etc. in sync
        }

        // 2) Update avatar from preset library (validated)
        if (avatar != null && avatarCatalog.isAllowed(avatar)) {
            userRepo.updateImageUrl(userId, avatar);
            session.setAttribute("userImage", avatar);
        }

        // 3) Replace tags (optional)
        List<String> tagList = (tags == null || tags.isBlank())
                ? List.of()
                : Arrays.stream(tags.split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .limit(8)
                        .toList();

        tagRepo.deleteAllByUserId(userId);
        if (!tagList.isEmpty()) {
            tagRepo.insertAll(userId, tagList);
        }

        // 4) Rehydrate model for the fragment that gets swapped by HTMX
        model.addAttribute("currentUserName", (String) session.getAttribute("userName"));
        model.addAttribute("currentUserImage", (String) session.getAttribute("userImage"));
        model.addAttribute("userTags", tagRepo.findNamesByUserId(userId));
        model.addAttribute("allClubs", clubRepo.findActiveClubsUserNotOrganizer(userId));

        // Return cover fragment if HTMX, else redirect to profile page
        return (hxRequest != null) ? "user/profile :: coverCard" : "redirect:/profile?tab=overview";
    }
}
