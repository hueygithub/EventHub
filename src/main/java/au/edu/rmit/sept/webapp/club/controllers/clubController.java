package au.edu.rmit.sept.webapp.club.controllers;

import au.edu.rmit.sept.webapp.club.services.ClubService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/clubs")
public class ClubController {
    private final ClubService clubService;

    public ClubController(ClubService clubService) {
        this.clubService = clubService;
    }

    @GetMapping
    public String listClubs(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            Model model) {
        model.addAttribute("clubs", clubService.searchClubs(q, category));
        model.addAttribute("searchContext", "clubs");
        model.addAttribute("q", q);
        model.addAttribute("category", category);
        return "club/club";
    }

    @GetMapping("/{id}")
    public String clubDetail(@PathVariable int id, Model model) {
        model.addAttribute("club", clubService.getClubById(id));
        model.addAttribute("searchContext", "clubs");
        return "club/detail";
    }
}