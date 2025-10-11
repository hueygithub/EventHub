package au.edu.rmit.sept.webapp.user.controllers;

import au.edu.rmit.sept.webapp.club.services.ClubService;
import au.edu.rmit.sept.webapp.user.services.UserService;
import au.edu.rmit.sept.webapp.common.services.ReportService;
import au.edu.rmit.sept.webapp.common.services.CommentUserReportService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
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
    private final CommentUserReportService cuReportService;

    @Autowired
    public AdminController(
            ClubService clubService,
            UserService userService,
            ReportService reportService,
            @Autowired(required = false) CommentUserReportService cuReportService) {

        this.clubService = clubService;
        this.userService = userService;
        this.reportService = reportService;

        this.cuReportService = (cuReportService != null) ? cuReportService : new CommentUserReportService(null) {
            @Override public int countPendingUserReports() { return 0; }
            @Override public int countPendingCommentReports() { return 0; }
            @Override public java.util.List<CommentReportRow> listPendingCommentReports() { return java.util.List.of(); }
            @Override public java.util.List<UserReportRow> listPendingUserReports() { return java.util.List.of(); }
            @Override public void approveCommentReport(int reportId, int commentId) {}
            @Override public void rejectCommentReport(int reportId) {}
            @Override public void approveUserReport(int reportId, long userId) {}
            @Override public void rejectUserReport(int reportId) {}
        };
    }

    private boolean notAdmin(HttpSession session) {
        Object isAdminAttr = session.getAttribute("isAdmin");
        if (Boolean.TRUE.equals(isAdminAttr)) return false;
        String email = (String) session.getAttribute("email");
        return (email == null) || !userService.isAdmin(email);
    }

    @GetMapping("/club-requests")
    public String viewClubRequests(HttpSession session, Model model) {
        if (notAdmin(session)) return "redirect:/login";
        model.addAttribute("clubRequests", clubService.getPendingOrganizers());
        model.addAttribute("reportedClubs", reportService.countPendingClubReports());
        model.addAttribute("reportedEvents", reportService.countPendingEventReports());
        model.addAttribute("reportedUsers", cuReportService.countPendingUserReports());
        model.addAttribute("reportedComments", cuReportService.countPendingCommentReports());
        model.addAttribute("clubRequestsCount", clubService.getPendingOrganizers().size());
        model.addAttribute("eventReports", reportService.getPendingEventReports());
        model.addAttribute("clubReports", reportService.getPendingClubReports());
        model.addAttribute("commentReports", cuReportService.listPendingCommentReports());
        model.addAttribute("userReports", cuReportService.listPendingUserReports());
        session.setAttribute("isAdmin", true);
        return "admin/dashboard";
    }

    @PostMapping("/club-requests/approve")
    public ResponseEntity<String> approve(@RequestParam Long userId,
                                          @RequestParam int clubId,
                                          HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        clubService.approveOrganizer(userId, clubId);
        return ResponseEntity.ok().header("HX-Refresh", "true").body("");
    }

    @PostMapping("/club-requests/reject")
    public ResponseEntity<String> reject(@RequestParam Long userId,
                                         @RequestParam int clubId,
                                         HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        clubService.rejectOrganizer(userId, clubId);
        return ResponseEntity.ok().header("HX-Refresh", "true").body("");
    }

    @GetMapping("/stats")
    public String statsFragment(Model model, HttpSession session) {
        String email = (String) session.getAttribute("email");
        boolean isAdminFlag = Boolean.TRUE.equals(session.getAttribute("isAdmin"));
        boolean isAdminEmail = email != null && userService.isAdmin(email);
        if (!isAdminFlag && !isAdminEmail) {
            return "user/login";
        }
        model.addAttribute("reportedClubs", reportService.countPendingClubReports());
        model.addAttribute("reportedEvents", reportService.countPendingEventReports());
        model.addAttribute("reportedUsers", cuReportService.countPendingUserReports());
        model.addAttribute("reportedComments", cuReportService.countPendingCommentReports());
        model.addAttribute("clubRequestsCount", clubService.getPendingOrganizers().size());
        return "admin/fragments :: stats";
    }

    @PostMapping("/reports/event/approve")
    public ResponseEntity<String> approveEventReport(@RequestParam int reportId,
                                                     @RequestParam int eventId,
                                                     HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        reportService.approveEventReport(reportId, eventId);
        return ResponseEntity.ok().header("HX-Refresh", "true").body("");
    }

    @PostMapping("/reports/event/reject")
    public ResponseEntity<String> rejectEventReport(@RequestParam int reportId,
                                                    HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        reportService.rejectEventReport(reportId);
        return ResponseEntity.ok().header("HX-Refresh", "true").body("");
    }

    @PostMapping("/reports/club/approve")
    public ResponseEntity<String> approveClubReport(@RequestParam int reportId,
                                                    @RequestParam int clubId,
                                                    HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        reportService.approveClubReport(reportId, clubId);
        return ResponseEntity.ok().header("HX-Refresh", "true").body("");
    }

    @PostMapping("/reports/club/reject")
    public ResponseEntity<String> rejectClubReport(@RequestParam int reportId,
                                                   HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        reportService.rejectClubReport(reportId);
        return ResponseEntity.ok().header("HX-Refresh", "true").body("");
    }

    @PostMapping("/reports/comment/approve")
    public ResponseEntity<String> approveCommentReport(@RequestParam int reportId,
                                                       @RequestParam int commentId,
                                                       HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        cuReportService.approveCommentReport(reportId, commentId);
        return ResponseEntity.ok().header("HX-Refresh", "true").body("");
    }

    @PostMapping("/reports/comment/reject")
    public ResponseEntity<String> rejectCommentReport(@RequestParam int reportId,
                                                      HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        cuReportService.rejectCommentReport(reportId);
        return ResponseEntity.ok().header("HX-Refresh", "true").body("");
    }

    @PostMapping("/reports/user/approve")
    public ResponseEntity<String> approveUserReport(@RequestParam int reportId,
                                                    @RequestParam long userId,
                                                    HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        cuReportService.approveUserReport(reportId, userId);
        return ResponseEntity.ok().header("HX-Refresh", "true").body("");
    }

    @PostMapping("/reports/user/reject")
    public ResponseEntity<String> rejectUserReport(@RequestParam int reportId,
                                                   HttpSession session) {
        if (notAdmin(session)) return ResponseEntity.status(401).body("");
        cuReportService.rejectUserReport(reportId);
        return ResponseEntity.ok().header("HX-Refresh", "true").body("");
    }
}