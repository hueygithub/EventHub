package au.edu.rmit.sept.webapp.common.controllers;

import au.edu.rmit.sept.webapp.user.repositories.NotificationRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@Profile("!test")
@ControllerAdvice
public class GlobalModelAttributes {

    private final NotificationRepository notificationRepository;

    public GlobalModelAttributes(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @ModelAttribute("notifCount")
    public String notifCount(HttpSession session) {
        Object uid = session != null ? session.getAttribute("userId") : null;
        if (uid == null) return "0";
        long userId = (uid instanceof Integer) ? ((Integer) uid).longValue() : (uid instanceof Long) ? (Long) uid : -1L;
        if (userId <= 0) return "0";
        try {
            return String.valueOf(notificationRepository.countByUser(userId));
        } catch (Exception e) {
            return "0";
        }
    }
}
