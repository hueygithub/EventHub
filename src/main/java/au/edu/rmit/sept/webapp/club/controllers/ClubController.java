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

    public ClubController(ClubService clubService, ReportService reportService, ClubEventService clubEventService) {
        this.clubService = clubService;
        this.reportService = reportService;
        this.clubEventService = clubEventService;
    }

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

    @PostMapping("/{id}/report")
    public String reportClub(@PathVariable int id,
                             @RequestParam String reason,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {

        Long userId = (session.getAttribute("userId") instanceof Number)
                ? ((Number) session.getAttribute("userId")).longValue()
                : null;
        if (userId == null) return "redirect:/login";

        reportService.reportClub(id, userId, reason);
        redirectAttributes.addFlashAttribute("message", "Thank you for your report.");
        return "redirect:/clubs/" + id;
    }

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