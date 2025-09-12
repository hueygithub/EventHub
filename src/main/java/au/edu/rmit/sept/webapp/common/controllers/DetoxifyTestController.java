package au.edu.rmit.sept.webapp.common.controllers;

import au.edu.rmit.sept.webapp.common.services.DetoxifyService;
import org.springframework.web.bind.annotation.*;

import com.fasterxml.jackson.databind.JsonNode;

@RestController
public class DetoxifyTestController {

    private final DetoxifyService detoxifyService;

    public DetoxifyTestController(DetoxifyService detoxifyService) {
        this.detoxifyService = detoxifyService;
    }

    // @GetMapping("/test-detoxify")
    // public String testDetoxify(@RequestParam String text) {
    //     String result = detoxifyService.getToxicCategory(text);
    //     return result != null ? result : "Not toxic";
    // }
    @GetMapping("/test-detoxify")
    public JsonNode testDetoxify(@RequestParam String text) {
        return detoxifyService.getToxicCategory(text);
    }

}