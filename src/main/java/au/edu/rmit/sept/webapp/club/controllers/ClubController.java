/**
 * Controller for handling club-related web requests, including listing clubs,
 * viewing club details, joining/unjoining clubs, reporting clubs, and organizer requests.
 * Maps to /clubs endpoints.
 */
package au.edu.rmit.sept.webapp.club.controllers;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.services.ClubService;
import au.edu.rmit.sept.webapp.common.services.ReportService;
import au.edu.rmit.sept.webapp.event.services.ClubEventService;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/clubs")
public class ClubController {

    private final ClubService clubService;
    private final ReportService reportService;
    private final ClubEventService clubEventService;

    public ClubController(ClubService clubService,
                          ReportService reportService,
                          ClubEventService clubEventService) {
        this.clubService = clubService;
        this.reportService = reportService;
        this.clubEventService = clubEventService;
    }

    /* ----------------------------- Admin: organizer requests ----------------------------- */

    /**
     * ADMIN: List all pending organizer requests.
     */
<<<<<<< HEAD
    @PostMapping("/{id}/unenroll")
    public String unenrollClub(@PathVariable int id, HttpSession session, RedirectAttributes redirectAttributes) {
        Long userId = (session.getAttribute("userId") instanceof Number)
                ? ((Number) session.getAttribute("userId")).longValue()
                : null;
        if (userId == null) return "redirect:/login";

        boolean removed = clubService.unenrollClub(userId, id);
        redirectAttributes.addFlashAttribute("message",
                removed ? "You have left the club." : "You are not a member of this club.");
=======
    @GetMapping("/pending-organizers")
    public String listPendingOrganizers(Model model) {
        model.addAttribute("pendingOrganizers", clubService.getPendingOrganizers());
        return "admin/pending_organizers";
    }

    /**
     * ADMIN: Approve a pending organizer request.
     */
    @PostMapping("/approve-organizer")
    public String approveOrganizer(@RequestParam Long userId,
                                   @RequestParam int clubId,
                                   RedirectAttributes redirectAttributes) {
        clubService.approveOrganizer(userId, clubId);
        redirectAttributes.addFlashAttribute("message", "Organizer approved.");
        return "redirect:/clubs/pending-organizers";
    }

    /**
     * ADMIN: Reject a pending organizer request.
     */
    @PostMapping("/reject-organizer")
    public String rejectOrganizer(@RequestParam Long userId,
                                  @RequestParam int clubId,
                                  RedirectAttributes redirectAttributes) {
        clubService.rejectOrganizer(userId, clubId);
        redirectAttributes.addFlashAttribute("message", "Organizer request rejected.");
        return "redirect:/clubs/pending-organizers";
    }

    /* --------------------------------- Create / Request organizer --------------------------------- */

    /**
     * Create a new club and request organizer role (pending approval).
     */
    @PostMapping("/create")
    public String createClub(@RequestParam String name,
                             @RequestParam(required = false) String description,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        Long userId = getUserId(session);
        if (userId == null) {
            return "redirect:/login";
        }
        int clubId = clubService.createClubPending(name, description);
        clubService.addUserAsPendingOrganiser(userId, clubId);
        redirectAttributes.addFlashAttribute("message", "Club created and request sent for organizer approval.");
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
        return "redirect:/profile?tab=overview";
    }

    /**
     * Request organizer role for an existing club (pending approval).
     */
    @PostMapping("/request-organizer")
    public String requestOrganizer(@RequestParam int clubId,
                                   HttpSession session,
                                   RedirectAttributes redirectAttributes) {
        Long userId = getUserId(session);
        if (userId == null) {
            return "redirect:/login";
        }
        clubService.addUserAsPendingOrganiser(userId, clubId);
        redirectAttributes.addFlashAttribute("message", "Request sent for organizer approval.");
        return "redirect:/profile?tab=overview";
    }

    /* --------------------------------- Membership actions --------------------------------- */

    /**
     * Join a club.
     */
    @PostMapping("/{id}/join")
    public String joinClub(@PathVariable int id,
                           HttpSession session,
                           RedirectAttributes redirectAttributes) {
        Long userId = getUserId(session);
        if (userId == null) {
            return "redirect:/login";
        }
        boolean joined = clubService.joinClub(userId, id);
        redirectAttributes.addFlashAttribute("message",
                joined ? "You have joined the club!" : "You are already a member.");
        return "redirect:/clubs/" + id;
    }

    /**
     * Unenroll (leave) a club.
     */
    @PostMapping("/{id}/unenroll")
    public String unenrollClub(@PathVariable int id,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        Long userId = getUserId(session);
        if (userId == null) {
            return "redirect:/login";
        }
        boolean removed = clubService.unenrollClub(userId, id);
        redirectAttributes.addFlashAttribute("message",
                removed ? "You have left the club." : "You are not a member of this club.");
        return "redirect:/profile?tab=overview";
    }

    /* --------------------------------- Browsing --------------------------------- */

    /**
     * List clubs. If logged in, also show user's clubs. Search and category filters optional.
     */
    @GetMapping
    public String listClubs(@RequestParam(required = false) String q,
                            @RequestParam(required = false) String category,
                            Model model,
                            HttpSession session) {
<<<<<<< HEAD

        Long userId = (session.getAttribute("userId") instanceof Number)
                ? ((Number) session.getAttribute("userId")).longValue()
                : null;

        List<ClubModel> yourClubs = clubService.getClubsForUser(userId);
        List<ClubModel> allClubs  = clubService.searchClubs(q, category);
=======
        Long userId = getUserId(session);
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45

        List<ClubModel> allClubs = clubService.searchClubs(q, category);
        model.addAttribute("clubs", allClubs);

        if (userId != null) {
            model.addAttribute("yourClubs", clubService.getClubsForUser(userId));
        }

        model.addAttribute("searchContext", "clubs");
        model.addAttribute("q", q);
        model.addAttribute("category", category);
        return "club/club";
    }

    /**
     * Club detail page with membership status and upcoming events for this club.
     */
    @GetMapping("/{id}")
    public String clubDetail(@PathVariable int id,
                             Model model,
                             HttpSession session) {
        model.addAttribute("club", clubService.getClubById(id));
        model.addAttribute("searchContext", "clubs");

<<<<<<< HEAD
        Long userId = (session.getAttribute("userId") instanceof Number)
                ? ((Number) session.getAttribute("userId")).longValue()
                : null;

        model.addAttribute("userId", userId);

        boolean isMember = userId != null && clubService.isUserMemberOfClub(userId, id);
        model.addAttribute("isMember", isMember);

        boolean isOrganizer = userId != null && clubService.isUserOrganizerOfClub(userId, id);
        model.addAttribute("isOrganizer", isOrganizer);
=======
        Long userId = getUserId(session);
        model.addAttribute("userId", userId);

        boolean isMember = (userId != null) && clubService.isUserMemberOfClub(userId, id);
        model.addAttribute("isMember", isMember);
    boolean isOrganizer = (userId != null) && clubService.isUserOrganizerOfClub(userId, id);
    model.addAttribute("isOrganizer", isOrganizer);
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45

        model.addAttribute("clubEvents", clubEventService.getUpcomingEventsForClub(id));
        return "club/detail";
    }

    /* --------------------------------- Reporting --------------------------------- */

    /**
     * Report a club.
     */
    @PostMapping("/{id}/report")
    public String reportClub(@PathVariable int id,
                             @RequestParam String reason,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
<<<<<<< HEAD

        Long userId = (session.getAttribute("userId") instanceof Number)
                ? ((Number) session.getAttribute("userId")).longValue()
                : null;
        if (userId == null) return "redirect:/login";

    public String reportClub(
        @PathVariable int id,
        @RequestParam String reason,
        HttpSession session,
        RedirectAttributes redirectAttributes
    ) {
        Object userIdObj = session.getAttribute("userId");
        Long userId = null;
        if (userIdObj instanceof Number) {
            userId = ((Number) userIdObj).longValue();
        }
=======
        Long userId = getUserId(session);
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
        if (userId == null) {
            return "redirect:/login";
        }
        reportService.reportClub(id, userId, reason);
        redirectAttributes.addFlashAttribute("message", "Thank you for your report.");
        return "redirect:/clubs/" + id;
    }

<<<<<<< HEAD
    /**
     * Handles POST request to join a club for the current user.
     * @param id Club ID
     * @param session HTTP session for user authentication
     * @param redirectAttributes Redirect attributes for flash messages
     * @return Redirect to club detail or login page
     */
    @PostMapping("/{id}/join")
    public String joinClub(@PathVariable int id, HttpSession session, RedirectAttributes redirectAttributes) {
        Long userId = (session.getAttribute("userId") instanceof Number)
                ? ((Number) session.getAttribute("userId")).longValue()
                : null;
        if (userId == null) return "redirect:/login";

        boolean joined = clubService.joinClub(userId, id);
        redirectAttributes.addFlashAttribute("message",
                joined ? "You have joined the club!" : "You are already a member.");
        return "redirect:/clubs/" + id;
=======
    /* --------------------------------- Helpers --------------------------------- */

    private Long getUserId(HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj instanceof Number n) {
            return n.longValue();
        }
        return null;
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
    }
}
