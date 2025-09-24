// src/main/java/au/edu/rmit/sept/webapp/admin/controllers/AdminController.java
package au.edu.rmit.sept.webapp.user.controllers;

import au.edu.rmit.sept.webapp.club.services.ClubService;
import au.edu.rmit.sept.webapp.user.services.UserService;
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

    public AdminController(ClubService clubService, UserService userService) {
        this.clubService = clubService;
        this.userService = userService;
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
        // Initial stats (replace if you have real counts)
        model.addAttribute("reportedClubs", 0);
        model.addAttribute("reportedEvents", 0);
        model.addAttribute("reportedUsers", 0);
        model.addAttribute("reportedComments", 0);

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
                .header("HX-Trigger", "refresh-stats")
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
                .header("HX-Trigger", "refresh-stats")
                .body("");
    }

    /** Small fragment endpoint to refresh the top stats card row */
    @GetMapping("/stats")
    public String statsFragment(Model model, HttpSession session) {
        if (notAdmin(session)) return "user/login";
        // TODO: replace with real counts
        model.addAttribute("reportedClubs", 0);
        model.addAttribute("reportedEvents", 0);
        model.addAttribute("reportedUsers", 0);
        model.addAttribute("reportedComments", 0);
        return "admin/fragments :: stats";
    }
}
