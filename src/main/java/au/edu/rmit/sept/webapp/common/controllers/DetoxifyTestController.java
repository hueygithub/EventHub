// src/main/java/au/edu/rmit/sept/webapp/common/controllers/DetoxifyTestController.java
package au.edu.rmit.sept.webapp.common.controllers;

import au.edu.rmit.sept.webapp.common.services.DetoxifyService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DetoxifyTestController {

    private final DetoxifyService detoxifyService;

    public DetoxifyTestController(DetoxifyService detoxifyService) {
        this.detoxifyService = detoxifyService;
    }

    /** Returns the raw Hugging Face JSON */
    @GetMapping("/test-detoxify")
    public JsonNode testDetoxify(@RequestParam String text) {
        return detoxifyService.getToxicJson(text);
    }

    // @GetMapping("/test-detoxify/label")
    // public String label(@RequestParam String text) {
    //     String label = detoxifyService.getToxicCategory(text);
    //     return label != null ? label : "Not toxic";
    // }
}
