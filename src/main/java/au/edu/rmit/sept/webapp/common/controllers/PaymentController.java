package au.edu.rmit.sept.webapp.common.controllers;

import au.edu.rmit.sept.webapp.common.services.PaymentService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

import jakarta.servlet.http.HttpSession;

@Controller
public class PaymentController {

    private final PaymentService paymentService;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/events/{eventId}/pay")
    public RedirectView payForEvent(
            @PathVariable int eventId,
            @RequestParam String eventName,
            @RequestParam long priceCents,
            HttpSession session // <-- Add this parameter
    ) throws Exception {
        // Check if user is logged in
        if (session.getAttribute("userId") == null) {
            return new RedirectView("/login");
        }
        // Redirect to upcoming events page after successful payment
        String successUrl = baseUrl + "/events/tickets?payment=success";
        String cancelUrl = baseUrl + "/events/" + eventId + "?payment=cancel";
        String checkoutUrl = paymentService.createCheckoutSession(eventName, priceCents, successUrl, cancelUrl);
        return new RedirectView(checkoutUrl);
    }
}
