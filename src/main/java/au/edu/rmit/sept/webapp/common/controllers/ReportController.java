
/**
 * Controller for handling event report submissions by users.
 * Allows users to report events for moderation or review.
 */
package au.edu.rmit.sept.webapp.common.controllers;

import jakarta.servlet.http.HttpSession;
import au.edu.rmit.sept.webapp.common.services.ReportService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;

@Controller
public class ReportController {
    private final ReportService reportService;


    /**
     * Constructs a ReportController with the required ReportService.
     * @param reportService Service for handling event reports
     */
    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }


    /**
     * Handles POST request to report an event for a given reason.
     * Checks user authentication and saves the report.
     * @param eventId Event ID being reported
     * @param reason Reason for reporting the event
     * @param session HTTP session for user authentication
     * @param redirectAttributes Redirect attributes for flash messages
     * @return Redirect to event detail or login page
     */
    @PostMapping("/events/{eventId}/report")
    public String reportEvent(
            @PathVariable int eventId,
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
        reportService.reportEvent(eventId, userId, reason);
        redirectAttributes.addFlashAttribute("message", "Thank you for your report.");
        return "redirect:/events/" + eventId;
    }
}