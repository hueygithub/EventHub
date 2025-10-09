package au.edu.rmit.sept.webapp.common;

import au.edu.rmit.sept.webapp.user.models.UserModel;
import au.edu.rmit.sept.webapp.user.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;

/**
 * Global controller advice to add user attributes to all models for views.
 */
@ControllerAdvice
public class GlobalControllerAdvice {

    /**
     * Injected UserRepository for user data access.
     */
    @Autowired
    private UserRepository userRepository;

    /**
     * Adds user attributes to the model for all controllers.
     * @param model Spring MVC model
     * @param session HTTP session
     */
    @ModelAttribute
    public void addUserAttributes(Model model, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId != null) {
            userRepository.findById(userId).ifPresent(user -> {
                model.addAttribute("currentUserName", user.getName());
                model.addAttribute("currentUserImage", user.getImageURL());
            });
        }
    }
}