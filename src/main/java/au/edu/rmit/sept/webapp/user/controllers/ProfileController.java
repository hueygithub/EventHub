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

import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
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

    public ProfileController(EventRepository eventRepo,
                             BadgeRepository badgeRepo,
                             ClubRepository clubRepo,
                             TagRepository tagRepo,
                             RsvpService rsvpService,
                             NotificationRepository notificationRepo,
                             UserRepository userRepo) {
        this.eventRepo = eventRepo;
        this.badgeRepo = badgeRepo;
        this.clubRepo = clubRepo;
        this.tagRepo  = tagRepo;
        this.rsvpService = rsvpService;
        this.notificationRepo = notificationRepo;
        this.userRepo = userRepo;
    }

    // ----- Helpers -----
    private Long requireUserId(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) throw new IllegalStateException("No user in session");
        return userId;
    }

    // ----- Pages -----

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
        //model.addAttribute("avatarIcons", avatarLibraryService.all()); 
        model.addAttribute("tab", tab);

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
                        .header("HX-Redirect", "/profile?tab=overview")
                        .build();
            }
            return "redirect:/profile?tab=overview";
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

    // ----- Profile update (HTMX fragment return) -----

    @PostMapping(value = "/profile/update", consumes = "multipart/form-data")
    @Transactional
    public String updateProfile(@RequestParam String name,
                                @RequestParam(required = false) String tags,
                                @RequestParam(required = false) MultipartFile avatar,
                                HttpSession session,
                                Model model) throws IOException {

        Long userId = requireUserId(session);

        // 1) Update display name
        String cleanName = name == null ? "" : name.trim();
        if (!cleanName.isBlank()) {
            userRepo.updateDisplayName(userId, cleanName);
            session.setAttribute("userName", cleanName); // keep navbar etc. in sync
        }

        // 2) Update avatar image
        String imageUrl = (String) session.getAttribute("userImage");
        try {
            if (avatar != null && !avatar.isEmpty()) {
                long maxBytes = 2L * 1024 * 1024; // 2MB
                if (avatar.getSize() > maxBytes) {
                    model.addAttribute("error", "Image is bigger than 2MB.");
                } else {
                    String ct = avatar.getContentType() == null ? "" : avatar.getContentType().toLowerCase();
                    boolean ok = ct.startsWith("image/png") || ct.startsWith("image/jpeg") || ct.equals("image/jpg");
                    if (!ok) {
                        model.addAttribute("error", "Only PNG or JPG images are allowed.");
                    } else {
                        Path root = Paths.get("uploads").toAbsolutePath();
                        Files.createDirectories(root);

                        String ext = ct.contains("png") ? "png" : "jpg";
                        String filename = "user-" + userId + "-" + System.currentTimeMillis() + "." + ext;

                        Path dest = root.resolve(filename);
                        avatar.transferTo(dest.toFile());

                        imageUrl = "/uploads/" + filename;
                        userRepo.updateImageUrl(userId, imageUrl);
                        session.setAttribute("userImage", imageUrl);
                        model.addAttribute("message", "Profile updated.");
                    }
                }
            }
        } catch (Exception ex) {
            model.addAttribute("error", "Could not upload image. Please try a smaller PNG/JPG.");
        }

        // 3) Replace tags (optional)
        List<String> tagList = (tags == null || tags.isBlank())
                ? List.of()
                : Arrays.stream(tags.split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .limit(8)
                        .toList();

        // If your TagRepository exposes different names, adjust these two lines:
        tagRepo.deleteAllByUserId(userId);
        if (!tagList.isEmpty()) {
            tagRepo.insertAll(userId, tagList);
        }

        // 4) Rehydrate model for the fragment that gets swapped by HTMX
        model.addAttribute("currentUserName", (String) session.getAttribute("userName"));
        model.addAttribute("currentUserImage", (String) session.getAttribute("userImage"));
        model.addAttribute("userTags", tagRepo.findNamesByUserId(userId));
        // the cover fragment contains the Organizer modal, so we must provide this again:
        model.addAttribute("allClubs", clubRepo.findActiveClubsUserNotOrganizer(userId));

        // Return ONLY the cover card fragment for hx-swap="outerHTML"
        return "user/profile :: coverCard";
    }
}
