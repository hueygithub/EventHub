
/**
 * Controller advice to provide navbar category data to all views.
 * Supplies categories and selected category for use in templates.
 */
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


    /**
     * Constructs a NavbarModelAdvice with the required TagService.
     * @param tags TagService for retrieving categories
     */
    public NavbarModelAdvice(TagService tags) {
        this.tags = tags;
    }


    /**
     * Provides a list of categories for the navbar.
     * @return List of category names
     */
    @ModelAttribute("categories")
    public List<String> categories() {
        try {
            return tags.getAllForNavbar();
        } catch (Exception e) {
            return List.of("All", "Music", "Tech", "Food", "Sports");
        }
    }


    /**
     * Provides the currently selected category for the navbar.
     * @param c The selected category (may be null)
     * @return The selected category string
     */
    @ModelAttribute("category")
    public String selectedCategory(@RequestParam(value = "category", required = false) String c) {
        return c;
    }
}
