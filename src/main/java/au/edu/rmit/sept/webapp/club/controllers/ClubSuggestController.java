
/**
 * REST controller for club name suggestions (autocomplete/search).
 * Provides an endpoint for suggesting clubs based on a query string.
 */
package au.edu.rmit.sept.webapp.club.controllers;

import au.edu.rmit.sept.webapp.club.services.ClubService;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.MediaType;
import java.util.List;
import java.util.Map;

@RestController
public class ClubSuggestController {
    private final ClubService clubService;

    /**
     * Constructs a ClubSuggestController with the required ClubService.
     * @param clubService Service for club operations
     */
    public ClubSuggestController(ClubService clubService) {
        this.clubService = clubService;
    }

    /**
     * Suggests clubs based on a search query (for autocomplete).
     * @param q The search query string
     * @return List of club suggestions as maps (id, name, description, imageURL)
     */
    @GetMapping(value = "/api/clubs/suggest", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<Map<String, Object>> suggestClubs(@RequestParam("q") String q) {
        return clubService.suggestClubs(q);
    }
}