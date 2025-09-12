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

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping("/events/{eventId}/report")
    public String reportEvent(
            @PathVariable int eventId,
            @RequestParam String reason,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        // Replace with your actual user ID retrieval logic
        Integer userId = (Integer) session.getAttribute("userId");
        reportService.reportEvent(eventId, userId, reason);
        redirectAttributes.addFlashAttribute("message", "Thank you for your report.");
        return "redirect:/events/" + eventId;
    }
}