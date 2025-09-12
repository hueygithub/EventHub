package au.edu.rmit.sept.webapp.club.controllers;

import au.edu.rmit.sept.webapp.club.services.ClubService;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.MediaType;
import java.util.List;
import java.util.Map;

@RestController
public class ClubSuggestController {
    private final ClubService clubService;

    public ClubSuggestController(ClubService clubService) {
        this.clubService = clubService;
    }

    @GetMapping(value = "/api/clubs/suggest", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<Map<String, Object>> suggestClubs(@RequestParam("q") String q) {
        return clubService.suggestClubs(q);
    }
}