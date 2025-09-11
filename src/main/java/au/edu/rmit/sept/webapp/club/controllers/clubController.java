package au.edu.rmit.sept.webapp.club.controllers;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import au.edu.rmit.sept.webapp.event.models.ClubSummary;

@Controller
public class clubController {

    @GetMapping("/clubs")
    public String testClubs(Model model) {
        // Dummy "your clubs"
        List<ClubSummary> yourClubs = List.of(
                makeClub(1, "Chess Club", "Sharpen your strategy with chess matches"),
                makeClub(2, "Music Club", "Jam sessions and live performances")
        );

        // Dummy "all clubs"
        List<ClubSummary> allClubs = List.of(
                makeClub(3, "Photography Club", "Capture moments together"),
                makeClub(4, "Drama Club", "Performances and theatre practice"),
                makeClub(5, "Hiking Club", "Weekend nature hikes"),
                makeClub(6, "Dance Club", "Dancey and theatre practice"),
                makeClub(7, "Bike Club", "Weekend nature rides")
        );

        model.addAttribute("yourClubs", yourClubs);
        model.addAttribute("allClubs", allClubs);

        return "club/all-clubs"; 
    }

    private ClubSummary makeClub(int id, String name, String description) {
        ClubSummary c = new ClubSummary();
        c.setClubId(id);
        c.setName(name);
        c.setDescription(description);
        return c;
    }
}
