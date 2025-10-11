// src/main/java/au/edu/rmit/sept/webapp/admin/controllers/AdminController.java
package au.edu.rmit.sept.webapp.user.controllers;

import au.edu.rmit.sept.webapp.club.services.ClubService;
import au.edu.rmit.sept.webapp.user.services.UserService;
import au.edu.rmit.sept.webapp.common.services.ReportService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final ClubService clubService;
    private final UserService userService;
    private final ReportService reportService;

    public AdminController(ClubService clubService, UserService userService, ReportService reportService) {
        this.clubService = clubService;
        this.userService = userService;
        this.reportService = reportService;
    }

    private boolean notAdmin(HttpSession session) {
        // If we already flagged admin in session (set during login or the admin page load), allow it
        Object isAdminAttr = session.getAttribute("isAdmin");
        if (Boolean.TRUE.equals(isAdminAttr)) return false;
        // Fallback to email-based check
        String email = (String) session.getAttribute("email");
        return (email == null) || !userService.isAdmin(email);
    }

    @GetMapping("/club-requests")
    public String viewClubRequests(HttpSession session, Model model) {
        if (notAdmin(session)) return "redirect:/login";

        model.addAttribute("clubRequests", clubService.getPendingOrganizers());
        // Stats
        model.addAttribute("reportedClubs", reportService.countPendingClubReports());
        model.addAttribute("reportedEvents", reportService.countPendingEventReports());
        model.addAttribute("reportedUsers", 0);
        model.addAttribute("reportedComments", 0);
        model.addAttribute("clubRequestsCount", clubService.getPendingOrganizers().size());

        // Pending Reports data for tables
        model.addAttribute("eventReports", reportService.getPendingEventReports());
        model.addAttribute("clubReports", reportService.getPendingClubReports());

        // New sections: wire as empty lists for now (replace with service calls when available)
        model.addAttribute("commentReports", java.util.List.of());
        model.addAttribute("userReports", java.util.List.of());

        session.setAttribute("isAdmin", true);
        return "admin/dashboard";
    }

    /** Approve -> userclub.status='organiser', and club.status='active' if 'pending' */
    @PostMapping("/club-requests/approve")
    public ResponseEntity<String> approve(@RequestParam Long userId,
                                          @RequestParam int clubId,
                                          HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        clubService.approveOrganizer(userId, clubId);
        // HTMX: returning empty 200 so hx-swap outerHTML:empty removes the row; also trigger stats refresh
        return ResponseEntity.ok()
            .header("HX-Refresh", "true")
            .body("");
    }

    /** Reject -> delete pending row (or revert to member) */
    @PostMapping("/club-requests/reject")
    public ResponseEntity<String> reject(@RequestParam Long userId,
                                         @RequestParam int clubId,
                                         HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        clubService.rejectOrganizer(userId, clubId);
        return ResponseEntity.ok()
            .header("HX-Refresh", "true")
            .body("");
    }

    /** Small fragment endpoint to refresh the top stats card row */
    @GetMapping("/stats")
    public String statsFragment(Model model, HttpSession session) {
        if (notAdmin(session)) return "user/login";
        model.addAttribute("reportedClubs", reportService.countPendingClubReports());
        model.addAttribute("reportedEvents", reportService.countPendingEventReports());
        model.addAttribute("reportedUsers", 0);
        model.addAttribute("reportedComments", 0);
        model.addAttribute("clubRequestsCount", clubService.getPendingOrganizers().size());
        return "admin/fragments :: stats";
    }

    // --- HTMX: Admin actions on reports ---
    @PostMapping("/reports/event/approve")
    public ResponseEntity<String> approveEventReport(@RequestParam int reportId,
                                                     @RequestParam int eventId,
                                                     HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        reportService.approveEventReport(reportId, eventId);
        return ResponseEntity.ok()
            .header("HX-Refresh", "true")
            .body("");
    }

    @PostMapping("/reports/event/reject")
    public ResponseEntity<String> rejectEventReport(@RequestParam int reportId,
                                                    HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        reportService.rejectEventReport(reportId);
        return ResponseEntity.ok()
            .header("HX-Refresh", "true")
            .body("");
    }

    @PostMapping("/reports/club/approve")
    public ResponseEntity<String> approveClubReport(@RequestParam int reportId,
                                                    @RequestParam int clubId,
                                                    HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        reportService.approveClubReport(reportId, clubId);
        return ResponseEntity.ok()
            .header("HX-Refresh", "true")
            .body("");
    }

    @PostMapping("/reports/club/reject")
    public ResponseEntity<String> rejectClubReport(@RequestParam int reportId,
                                                   HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        reportService.rejectClubReport(reportId);
        return ResponseEntity.ok()
            .header("HX-Refresh", "true")
            .body("");
    }

    // --- NEW: HTMX admin actions for comment reports ---
    @PostMapping("/reports/comment/approve")
    public ResponseEntity<String> approveCommentReport(@RequestParam int reportId,
                                                       @RequestParam int commentId,
                                                       HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        // TODO: integrate with reportService.approveCommentReport(reportId, commentId);
        return ResponseEntity.ok()
            .header("HX-Refresh", "true")
            .body("");
    }

    @PostMapping("/reports/comment/reject")
    public ResponseEntity<String> rejectCommentReport(@RequestParam int reportId,
                                                      HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        // TODO: integrate with reportService.rejectCommentReport(reportId);
        return ResponseEntity.ok()
            .header("HX-Refresh", "true")
            .body("");
    }

    // --- NEW: HTMX admin actions for user account reports ---
    @PostMapping("/reports/user/approve")
    public ResponseEntity<String> approveUserReport(@RequestParam int reportId,
                                                    @RequestParam long userId,
                                                    HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        // TODO: integrate with reportService.approveUserReport(reportId, userId);
        return ResponseEntity.ok()
            .header("HX-Refresh", "true")
            .body("");
    }

    @PostMapping("/reports/user/reject")
    public ResponseEntity<String> rejectUserReport(@RequestParam int reportId,
                                                   HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        // TODO: integrate with reportService.rejectUserReport(reportId);
        return ResponseEntity.ok()
            .header("HX-Refresh", "true")
            .body("");
    }
}
