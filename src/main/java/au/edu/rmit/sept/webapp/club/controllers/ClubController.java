
/**
 * Controller for handling club-related web requests, including listing clubs,
 * viewing club details, joining/unjoining clubs, and reporting clubs.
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
        Long userId = (session.getAttribute("userId") instanceof Number)
                ? ((Number) session.getAttribute("userId")).longValue()
                : null;
        if (userId == null) return "redirect:/login";

        boolean removed = clubService.unenrollClub(userId, id);
        redirectAttributes.addFlashAttribute("message",
                removed ? "You have left the club." : "You are not a member of this club.");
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
    public String listClubs(@RequestParam(required = false) String q,
                            @RequestParam(required = false) String category,
                            Model model,
                            HttpSession session) {

        Long userId = (session.getAttribute("userId") instanceof Number)
                ? ((Number) session.getAttribute("userId")).longValue()
                : null;

        List<ClubModel> yourClubs = clubService.getClubsForUser(userId);
        List<ClubModel> allClubs  = clubService.searchClubs(q, category);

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

        Long userId = (session.getAttribute("userId") instanceof Number)
                ? ((Number) session.getAttribute("userId")).longValue()
                : null;

        model.addAttribute("userId", userId);

        boolean isMember = userId != null && clubService.isUserMemberOfClub(userId, id);
        model.addAttribute("isMember", isMember);

        boolean isOrganizer = userId != null && clubService.isUserOrganizerOfClub(userId, id);
        model.addAttribute("isOrganizer", isOrganizer);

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
    public String reportClub(@PathVariable int id,
                             @RequestParam String reason,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {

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
        Long userId = (session.getAttribute("userId") instanceof Number)
                ? ((Number) session.getAttribute("userId")).longValue()
                : null;
        if (userId == null) return "redirect:/login";

        boolean joined = clubService.joinClub(userId, id);
        redirectAttributes.addFlashAttribute("message",
                joined ? "You have joined the club!" : "You are already a member.");
        return "redirect:/clubs/" + id;
    }
}