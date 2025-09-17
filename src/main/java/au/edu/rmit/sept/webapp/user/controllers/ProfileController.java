package au.edu.rmit.sept.webapp.user.controllers;

import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import au.edu.rmit.sept.webapp.club.repositories.ClubRepository;
import au.edu.rmit.sept.webapp.user.repositories.BadgeRepository;
import au.edu.rmit.sept.webapp.common.repositories.TagRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.servlet.http.HttpSession;
import java.util.List;


@Controller
public class ProfileController {

    private final EventRepository eventRepo;
    private final BadgeRepository badgeRepo;
    private final ClubRepository clubRepo;
    private final TagRepository tagRepo;

    public ProfileController(EventRepository eventRepo,
                            BadgeRepository badgeRepo,
                            ClubRepository clubRepo,
                            TagRepository tagRepo) {
        this.eventRepo = eventRepo;
        this.badgeRepo = badgeRepo;
        this.clubRepo = clubRepo;
        this.tagRepo   = tagRepo;
    }


    @GetMapping("/profile")
    public String profilePage(@RequestParam(name = "tab", defaultValue = "overview") String tab,
                              HttpSession session,
                              Model model) {

        Long userId = (Long) session.getAttribute("userId");
        String userName  = (String) session.getAttribute("userName");
        String userImage = (String) session.getAttribute("userImage");

        if (userId == null) return "redirect:/login";

        model.addAttribute("currentUserName", userName);
        model.addAttribute("currentUserImage", userImage);
        model.addAttribute("tab", tab);

        if ("overview".equals(tab)) {
            var userTags = tagRepo.findNamesByUserId(userId);
            model.addAttribute("userTags", userTags != null ? userTags : List.of());
            model.addAttribute("badges",        badgeRepo.findByUserId(userId));
            model.addAttribute("currentEvents", eventRepo.findUpcomingForUser(userId));
            model.addAttribute("pastEvents",    eventRepo.findPastForUser(userId));
            model.addAttribute("clubs",         clubRepo.findClubsForUser(userId));
        } else if ("notifications".equals(tab)) {
            model.addAttribute("notifications", java.util.List.of());
        }

        return "user/profile";
    }
}
