
/**
 * Controller for handling club-related web requests, including listing clubs,
 * viewing club details, joining/unjoining clubs, and reporting clubs.
 * Maps to /clubs endpoints.
 */
package au.edu.rmit.sept.webapp.club.controllers;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.services.ClubService;
import au.edu.rmit.sept.webapp.common.services.ReportService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import au.edu.rmit.sept.webapp.event.services.ClubEventService;

import jakarta.servlet.http.HttpSession;
import au.edu.rmit.sept.webapp.club.models.ClubModel;
import java.util.List;

@Controller
@RequestMapping("/clubs")
public class ClubController {

    /**
     * ADMIN: List all pending organizer requests.
     */
    @GetMapping("/pending-organizers")
    public String listPendingOrganizers(Model model) {
        model.addAttribute("pendingOrganizers", clubService.getPendingOrganizers());
        return "admin/pending_organizers";
    }

    /**
     * ADMIN: Approve a pending organizer request.
     */
    @PostMapping("/approve-organizer")
    public String approveOrganizer(@RequestParam Long userId, @RequestParam int clubId, RedirectAttributes redirectAttributes) {
        clubService.approveOrganizer(userId, clubId);
        redirectAttributes.addFlashAttribute("message", "Organizer approved.");
        return "redirect:/clubs/pending-organizers";
    }

    /**
     * ADMIN: Reject a pending organizer request.
     */
    @PostMapping("/reject-organizer")
    public String rejectOrganizer(@RequestParam Long userId, @RequestParam int clubId, RedirectAttributes redirectAttributes) {
        clubService.rejectOrganizer(userId, clubId);
        redirectAttributes.addFlashAttribute("message", "Organizer request rejected.");
        return "redirect:/clubs/pending-organizers";
    }
    /**
     * Handles POST request to create a new club and request organizer role (pending approval).
     */
    @PostMapping("/create")
    public String createClub(@RequestParam String name,
                             @RequestParam(required = false) String description,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        Object userIdObj = session.getAttribute("userId");
        Long userId = null;
        if (userIdObj instanceof Number) {
            userId = ((Number) userIdObj).longValue();
        }
        if (userId == null) {
            return "redirect:/login";
        }
        int clubId = clubService.createClubPending(name, description);
        clubService.addUserAsPendingOrganiser(userId, clubId);
        redirectAttributes.addFlashAttribute("message", "Club created and request sent for organizer approval.");
        return "redirect:/profile?tab=overview";
    }

    /**
     * Handles POST request to request organizer role for an existing club (pending approval).
     */
    @PostMapping("/request-organizer")
    public String requestOrganizer(@RequestParam int clubId,
                                  HttpSession session,
                                  RedirectAttributes redirectAttributes) {
        Object userIdObj = session.getAttribute("userId");
        Long userId = null;
        if (userIdObj instanceof Number) {
            userId = ((Number) userIdObj).longValue();
        }
        if (userId == null) {
            return "redirect:/login";
        }
        clubService.addUserAsPendingOrganiser(userId, clubId);
        redirectAttributes.addFlashAttribute("message", "Request sent for organizer approval.");
        return "redirect:/profile?tab=overview";
    }
    private final ClubService clubService;
    private final ReportService reportService;
    private final ClubEventService clubEventService;

    /**
     * Constructs a ClubController with required services.
     * @param clubService Service for club operations
     * @param reportService Service for reporting clubs
     * @param clubEventService Service for club event operations
     */
    public ClubController(ClubService clubService, ReportService reportService, ClubEventService clubEventService) {
        this.clubService = clubService;
        this.reportService = reportService;
        this.clubEventService = clubEventService;
    }

    /**
     * Handles POST request to unenroll the current user from a club.
     * @param id Club ID
     * @param session HTTP session for user authentication
     * @param redirectAttributes Redirect attributes for flash messages
     * @return Redirect to profile or login page
     */
    @PostMapping("/{id}/unenroll")
    public String unenrollClub(@PathVariable int id, HttpSession session, RedirectAttributes redirectAttributes) {
        Object userIdObj = session.getAttribute("userId");
        Long userId = null;
        if (userIdObj instanceof Number) {
            userId = ((Number) userIdObj).longValue();
        }
        if (userId == null) {
            return "redirect:/login";
        }
        boolean removed = clubService.unenrollClub(userId, id);
        if (removed) {
            redirectAttributes.addFlashAttribute("message", "You have left the club.");
        } else {
            redirectAttributes.addFlashAttribute("message", "You are not a member of this club.");
        }
        return "redirect:/profile?tab=overview";
    }

    /**
     * Handles GET request to list all clubs and user's clubs, with optional search and category filter.
     * @param q Optional search query
     * @param category Optional category filter
     * @param model Model for view attributes
     * @param session HTTP session for user authentication
     * @return View name for club list
     */
    @GetMapping
    public String listClubs(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            Model model,
            HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        Long userId = null;
        if (userIdObj instanceof Number) {
            if (userIdObj instanceof Number) {
                userId = ((Number) userIdObj).longValue();
            }
            if (userId == null) {
                redirectAttributes.addFlashAttribute("error", "You must be logged in to request organizer role.");
                return "redirect:/login";
            }
            clubService.addUserAsPendingOrganiser(userId, clubId);
            redirectAttributes.addFlashAttribute("message", "Your request to become an organizer has been sent to the admin for approval.");
            return "redirect:/profile?tab=overview";
        model.addAttribute("yourClubs", yourClubs);
        model.addAttribute("clubs", allClubs);
        model.addAttribute("searchContext", "clubs");
        model.addAttribute("q", q);
        model.addAttribute("category", category);
        return "club/club";
    }

    /**
     * Handles GET request to show details for a specific club.
     * @param id Club ID
     * @param model Model for view attributes
     * @param session HTTP session for user authentication
     * @return View name for club detail
     */
    @GetMapping("/{id}")
    public String clubDetail(@PathVariable int id, Model model, HttpSession session) {
        model.addAttribute("club", clubService.getClubById(id));
        model.addAttribute("searchContext", "clubs");
        Object userIdObj = session.getAttribute("userId");
        Long userId = null;
        if (userIdObj instanceof Number) {
            userId = ((Number) userIdObj).longValue();
        }
        model.addAttribute("userId", userId);
        boolean isMember = false;
        if (userId != null) {
            isMember = clubService.isUserMemberOfClub(userId, id);
        }
        model.addAttribute("isMember", isMember);
        // Add upcoming events for this club
        model.addAttribute("clubEvents", clubEventService.getUpcomingEventsForClub(id));
        return "club/detail";
    }

    /**
     * Handles POST request to report a club for a given reason.
     * @param id Club ID
     * @param reason Reason for report
     * @param session HTTP session for user authentication
     * @param redirectAttributes Redirect attributes for flash messages
     * @return Redirect to club detail or login page
     */
    @PostMapping("/{id}/report")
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
        if (userId == null) {
            return "redirect:/login";
        }
        // Save the club report
        reportService.reportClub(id, userId, reason);
        redirectAttributes.addFlashAttribute("message", "Thank you for your report.");
        return "redirect:/clubs/" + id;
    }

    /**
     * Handles POST request to join a club for the current user.
     * @param id Club ID
     * @param session HTTP session for user authentication
     * @param redirectAttributes Redirect attributes for flash messages
     * @return Redirect to club detail or login page
     */
    @PostMapping("/{id}/join")
    public String joinClub(@PathVariable int id, HttpSession session, RedirectAttributes redirectAttributes) {
        Object userIdObj = session.getAttribute("userId");
        Long userId = null;
        if (userIdObj instanceof Number) {
            userId = ((Number) userIdObj).longValue();
        }
        if (userId == null) {
            return "redirect:/login";
        }
        boolean joined = clubService.joinClub(userId, id);
        if (joined) {
            redirectAttributes.addFlashAttribute("message", "You have joined the club!");
        } else {
            redirectAttributes.addFlashAttribute("message", "You are already a member.");
        }
        return "redirect:/clubs/" + id;
    }
}