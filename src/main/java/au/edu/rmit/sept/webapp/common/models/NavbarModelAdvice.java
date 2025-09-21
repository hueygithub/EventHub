package au.edu.rmit.sept.webapp.common.models;

import au.edu.rmit.sept.webapp.common.services.TagService;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@ControllerAdvice
@Component
public class NavbarModelAdvice {

    private final TagService tags;

    public NavbarModelAdvice(TagService tags) {
        this.tags = tags;
    }

    @ModelAttribute("categories")
    public List<String> categories() {
        try {
            return tags.getAllForNavbar();
        } catch (Exception e) {
            return List.of("All", "Music", "Tech", "Food", "Sports");
        }
    }

    @ModelAttribute("category")
    public String selectedCategory(@RequestParam(value = "category", required = false) String c) {
        return c;
    }
}
