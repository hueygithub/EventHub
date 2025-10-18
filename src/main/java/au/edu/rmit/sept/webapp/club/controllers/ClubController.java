package au.edu.rmit.sept.webapp.club.controllers;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.models.PastEventGallery;
import au.edu.rmit.sept.webapp.club.services.ClubService;
import au.edu.rmit.sept.webapp.common.services.ReportService;
import au.edu.rmit.sept.webapp.common.services.TagService;
import au.edu.rmit.sept.webapp.event.services.ClubEventService;
import au.edu.rmit.sept.webapp.event.services.EventService;
import au.edu.rmit.sept.webapp.common.services.LocationValidationService;
import au.edu.rmit.sept.webapp.event.repositories.EventReadRepository;
import au.edu.rmit.sept.webapp.common.services.ModerationService;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

@Controller
@RequestMapping("/clubs")
public class ClubController {

    private final ClubService clubService;
    private final ReportService reportService;
    private final ClubEventService clubEventService;
    private final EventService eventService;
    private final TagService tagService;
    private final LocationValidationService locationValidationService;
    private final ModerationService moderationService;
    private EventReadRepository eventReadRepository;

    @Autowired
    public ClubController(ClubService clubService,
                          ReportService reportService,
                          ClubEventService clubEventService,
                          EventService eventService,
                          LocationValidationService locationValidationService,
                          TagService tagService,
                          EventReadRepository eventReadRepository,
                          ModerationService moderationService) {
        this.clubService = clubService;
        this.reportService = reportService;
        this.clubEventService = clubEventService;
        this.eventService = eventService;
        this.locationValidationService = locationValidationService;
        this.tagService = tagService;
        this.eventReadRepository = eventReadRepository;
        this.moderationService = moderationService;
    }

    public ClubController(ClubService clubService,
                          ReportService reportService,
                          ClubEventService clubEventService,
                          EventService eventService,
                          LocationValidationService locationValidationService,
                          TagService tagService) {
        this.clubService = clubService;
        this.reportService = reportService;
        this.clubEventService = clubEventService;
        this.eventService = eventService;
        this.locationValidationService = locationValidationService;
        this.tagService = tagService;
        this.eventReadRepository = null;
        this.moderationService = null;
    }

    @GetMapping("/pending-organizers")
    public String listPendingOrganizers(Model model) {
        model.addAttribute("pendingOrganizers", clubService.getPendingOrganizers());
        return "admin/pending_organizers";
    }

    @PostMapping("/approve-organizer")
    public String approveOrganizer(@RequestParam Long userId,
                                   @RequestParam int clubId,
                                   RedirectAttributes redirectAttributes) {
        clubService.approveOrganizer(userId, clubId);
        redirectAttributes.addFlashAttribute("message", "Organizer approved.");
        return "redirect:/clubs/pending-organizers";
    }

    @PostMapping("/reject-organizer")
    public String rejectOrganizer(@RequestParam Long userId,
                                  @RequestParam int clubId,
                                  RedirectAttributes redirectAttributes) {
        clubService.rejectOrganizer(userId, clubId);
        redirectAttributes.addFlashAttribute("error", "Organizer request rejected.");
        return "redirect:/clubs/pending-organizers";
    }

    @PostMapping("/create")
    public String createClub(@RequestParam String name,
                             @RequestParam(required = false) String description,
                             @RequestParam(name = "image", required = false) MultipartFile image,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        Long userId = getUserId(session);
        if (userId == null) return "redirect:/login";
        int clubId = clubService.createClubPending(name, description);
        try {
            if (image != null && !image.isEmpty()) {
                String ct = image.getContentType();
                if (ct != null && ct.toLowerCase().startsWith("image/")) {
                    clubService.setClubImage(clubId, image.getBytes(), ct, image.getOriginalFilename());
                } else {
                    redirectAttributes.addFlashAttribute("error", "Unsupported file type. Please upload an image.");
                }
            }
        } catch (Exception ignored) {}
        clubService.addUserAsPendingOrganiser(userId, clubId);
        clubService.addNotificationForOrganizerRequest(userId, clubId, true);
        clubService.notifyClubSubmission(userId, clubId);
        redirectAttributes.addFlashAttribute("message", "Club created and request sent for organizer approval.");
        return "redirect:/profile?tab=overview";
    }

    @PostMapping("/request-organizer")
    public String requestOrganizer(@RequestParam int clubId,
                                   HttpSession session,
                                   RedirectAttributes redirectAttributes) {
        Long userId = getUserId(session);
        if (userId == null) return "redirect:/login";
        if (clubService.isUserAlreadyOrganizerOrMember(userId, clubId)) {
            redirectAttributes.addFlashAttribute("message", "You are already a member or organizer of this club.");
            return "redirect:/profile?tab=overview";
        }
        clubService.addUserAsPendingOrganiser(userId, clubId);
        clubService.addNotificationForOrganizerRequest(userId, clubId, false);
        redirectAttributes.addFlashAttribute("message", "Request sent for organizer approval.");
        return "redirect:/profile?tab=overview";
    }

    @PostMapping("/{id}/join")
    public String joinClub(@PathVariable int id,
                           HttpSession session,
                           RedirectAttributes redirectAttributes) {
        Long userId = getUserId(session);
        if (userId == null) return "redirect:/login";
        boolean joined = clubService.joinClub(userId, id);
        redirectAttributes.addFlashAttribute("message", joined ? "You have joined the club!" : "You are already a member.");
        return "redirect:/clubs/" + id;
    }

    @PostMapping("/{id}/unenroll")
    public String unenrollClub(@PathVariable int id,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        Long userId = getUserId(session);
        if (userId == null) return "redirect:/login";
        boolean removed = clubService.unenrollClub(userId, id);
        redirectAttributes.addFlashAttribute("message", removed ? "You have left the club." : "You are not a member of this club.");
        return "redirect:/profile?tab=overview";
    }

    @GetMapping
    public String listClubs(@RequestParam(required = false) String q,
                            @RequestParam(required = false) String category,
                            Model model,
                            HttpSession session) {
        Long userId = getUserId(session);
        List<ClubModel> allClubs = (userId == null) ? clubService.searchClubs(q, category) : clubService.searchClubsExcludingUser(q, category, userId);
        model.addAttribute("clubs", allClubs);
        if (userId != null) model.addAttribute("yourClubs", clubService.getClubsForUser(userId));
        model.addAttribute("searchContext", "clubs");
        model.addAttribute("q", q);
        model.addAttribute("category", category);
        return "club/club";
    }

    @GetMapping("/{id}")
    public String clubDetail(@PathVariable int id,
                             Model model,
                             HttpSession session) {
        model.addAttribute("club", clubService.getClubById(id));
        model.addAttribute("searchContext", "clubs");
        Long userId = getUserId(session);
        model.addAttribute("userId", userId);
        boolean isMember = (userId != null) && clubService.isUserMemberOfClub(userId, id);
        model.addAttribute("isMember", isMember);
        boolean isOrganizer = (userId != null) && clubService.isUserOrganizerOfClub(userId, id);
        model.addAttribute("isOrganizer", isOrganizer);
        try { model.addAttribute("memberCount", clubService.countMembers(id)); } catch (Exception ignored) { model.addAttribute("memberCount", 0); }
        model.addAttribute("clubEvents", clubEventService.getUpcomingEventsForClub(id));
        try {
            var allTags = tagService.getAllForNavbar();
            model.addAttribute("allTags", allTags != null ? allTags : java.util.List.of());
        } catch (Exception ignore) {
            model.addAttribute("allTags", java.util.List.of());
        }
        try { model.addAttribute("pastGalleries", clubService.listPastGalleries(id)); } catch (Exception ignored) { model.addAttribute("pastGalleries", java.util.List.of()); }
        try {
            if (eventReadRepository != null) {
                var past = eventReadRepository.listPastEventsForClub(id);
                model.addAttribute("pastEvents", past);
            } else {
                model.addAttribute("pastEvents", java.util.Collections.emptyList());
            }
        } catch (Exception ignored) {
            model.addAttribute("pastEvents", java.util.Collections.emptyList());
        }
        return "club/detail";
    }

    @PostMapping("/{id}/edit")
    public String editClub(@PathVariable int id,
                           @RequestParam String name,
                           @RequestParam(required = false) String description,
                           HttpSession session,
                           RedirectAttributes redirectAttributes) {
        Long userId = getUserId(session);
        if (userId == null) return "redirect:/login";
        boolean updated = clubService.updateClubDetails(userId, id, name, description);
        redirectAttributes.addFlashAttribute("message", updated ? "Club details updated." : "You are not allowed to edit this club or provided data was invalid.");
        return "redirect:/clubs/" + id;
    }

    @PostMapping("/{id}/delete")
    public String deleteClub(@PathVariable int id,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        Long userId = getUserId(session);
        if (userId == null) return "redirect:/login";
        boolean deleted = clubService.deleteClub(userId, id);
        if (deleted) {
            redirectAttributes.addFlashAttribute("message", "Club deleted.");
            return "redirect:/clubs";
        }
        redirectAttributes.addFlashAttribute("error", "You are not allowed to delete this club.");
        return "redirect:/clubs/" + id;
    }

    @PostMapping("/{id}/report")
    public String reportClub(@PathVariable int id,
                             @RequestParam String reason,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        Long userId = getUserId(session);
        if (userId == null) return "redirect:/login";
        reportService.reportClub(id, userId, reason);
        redirectAttributes.addFlashAttribute("message", "Thank you for your report.");
        return "redirect:/clubs/" + id;
    }

    @PostMapping("/{id}/events/create")
    public String createEventForClub(@PathVariable int id,
                                     @RequestParam String name,
                                     @RequestParam(required = false) String description,
                                     @RequestParam String date,
                                     @RequestParam String location,
                                     @RequestParam Integer capacity,
                                     @RequestParam java.math.BigDecimal price,
                                     @RequestParam(name = "image", required = false) MultipartFile image,
                                     @RequestParam(name = "tags", required = false) java.util.List<String> tags,
                                     HttpSession session,
                                     RedirectAttributes redirectAttributes) {
        Long userId = getUserId(session);
        if (userId == null) return "redirect:/login";
        String nm = name == null ? "" : name.trim();
        String desc = description == null ? "" : description.trim();
        if (nm.isEmpty()) { redirectAttributes.addFlashAttribute("error", "Event name is required."); return "redirect:/clubs/" + id; }
        if (desc.isEmpty()) { redirectAttributes.addFlashAttribute("error", "Description is required."); return "redirect:/clubs/" + id; }
        if (moderationService != null) {
            var r1 = moderationService.check(nm);
            if (r1.flagged()) {
                redirectAttributes.addFlashAttribute("moderationBlocked", true);
                redirectAttributes.addFlashAttribute("moderationMsg", "Your event name seems inappropriate and was blocked. Please rephrase and try again.");
                redirectAttributes.addFlashAttribute("lastEventName", nm);
                redirectAttributes.addFlashAttribute("lastEventDescription", desc);
                return "redirect:/clubs/" + id + "?open=createEvent";
            }
            var r2 = moderationService.check(desc);
            if (r2.flagged()) {
                redirectAttributes.addFlashAttribute("moderationBlocked", true);
                redirectAttributes.addFlashAttribute("moderationMsg", "Your event description seems inappropriate and was blocked. Please rephrase and try again.");
                redirectAttributes.addFlashAttribute("lastEventName", nm);
                redirectAttributes.addFlashAttribute("lastEventDescription", desc);
                return "redirect:/clubs/" + id + "?open=createEvent";
            }
        }
        java.time.LocalDateTime dt = null;
        try { dt = java.time.LocalDateTime.parse(date); } catch (Exception e) { dt = null; }
        if (dt == null) { redirectAttributes.addFlashAttribute("error", "Please enter a valid date and time."); return "redirect:/clubs/" + id; }
        if (location != null) location = location.trim();
        if (location == null || location.isBlank() || location.length() > 200) { redirectAttributes.addFlashAttribute("error", "Location is required and must be 200 characters or fewer."); return "redirect:/clubs/" + id; }
        if (capacity == null || capacity < 0) { redirectAttributes.addFlashAttribute("error", "Capacity is required and must be zero or more."); return "redirect:/clubs/" + id; }
        if (price == null || price.compareTo(java.math.BigDecimal.ZERO) < 0) { redirectAttributes.addFlashAttribute("error", "Price is required and must be zero or more."); return "redirect:/clubs/" + id; }
        java.util.List<String> cleanTags = java.util.Collections.emptyList();
        if (tags != null) {
            cleanTags = tags.stream().filter(java.util.Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).distinct().toList();
        }
        if (cleanTags.isEmpty()) { redirectAttributes.addFlashAttribute("error", "Please select at least one tag."); return "redirect:/clubs/" + id; }
        boolean validGeo = false;
        try { validGeo = locationValidationService.isValidLocation(location); } catch (Exception ignore) {}
        if (!validGeo) { redirectAttributes.addFlashAttribute("error", "Please enter a valid place or address."); return "redirect:/clubs/" + id; }
        byte[] imgBytes = null; String imgCt = null; String imgFn = null;
        try {
            if (image != null && !image.isEmpty()) {
                String ct = image.getContentType();
                if (ct != null && ct.toLowerCase().startsWith("image/")) {
                    imgBytes = image.getBytes(); imgCt = ct; imgFn = image.getOriginalFilename();
                } else {
                    redirectAttributes.addFlashAttribute("message", "Unsupported file type. Please upload an image.");
                    return "redirect:/clubs/" + id;
                }
            }
        } catch (Exception ignored) {}
        Integer eventId = eventService.createEventForClub(userId, id, nm, desc, dt, location, capacity, price, imgBytes, imgCt, imgFn, cleanTags);
        if (eventId != null) {
            redirectAttributes.addFlashAttribute("message", "Event created.");
            try { eventService.notifyNewEvent(eventId, id, cleanTags); } catch (Exception ignored) {}
            return "redirect:/events/" + eventId;
        }
        redirectAttributes.addFlashAttribute("error", "You are not allowed to create events for this club or data was invalid.");
        return "redirect:/clubs/" + id;
    }

    @GetMapping("/{id}/image")
    public ResponseEntity<?> getClubImage(@PathVariable int id) {
        var img = clubService.fetchClubImage(id);
        if (img == null || img.data() == null || img.data().length == 0) return ResponseEntity.notFound().build();
        ByteArrayResource body = new ByteArrayResource(img.data());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, img.contentType() != null ? img.contentType() : "application/octet-stream")
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600")
                .body(body);
    }

    @PostMapping("/{id}/past-gallery")
    public String createPastGallery(@PathVariable int id,
                                    @RequestParam("title") String title,
                                    @RequestParam("pictures") List<MultipartFile> pictures,
                                    HttpSession session,
                                    RedirectAttributes ra) {
        Long userId = getUserId(session);
        if (userId == null) return "redirect:/login";
        java.nio.file.Path uploadRoot = java.nio.file.Paths.get("uploads", "past-gallery");
        String publicBase = "/media/past-gallery";
        boolean ok = clubService.createPastGallery(userId, id, title, pictures, uploadRoot, publicBase);
        ra.addFlashAttribute("message", ok ? "Gallery added" : "Failed to add gallery (check files & title).");
        return "redirect:/clubs/" + id + "#past-gallery";
    }

    private Long getUserId(HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj instanceof Number n) return n.longValue();
        return null;
    }
}