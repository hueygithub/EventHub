
package au.edu.rmit.sept.webapp.common.controllers;

import au.edu.rmit.sept.webapp.common.services.PaymentService;
import au.edu.rmit.sept.webapp.event.services.RsvpService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

import jakarta.servlet.http.HttpSession;

@Controller
public class PaymentController {

    // Show ticket confirmation page for free/paid tickets
    @GetMapping("/events/tickets")
    public String showTicketConfirmation(@RequestParam(required = false) String payment) {
        if ("success".equalsIgnoreCase(payment)) {
            return "event/ticket-success";
        } else {
            return "event/ticket-fail";
        }
    }

    private final PaymentService paymentService;
    private final RsvpService rsvpService;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    public PaymentController(PaymentService paymentService, RsvpService rsvpService) {
        this.paymentService = paymentService;
        this.rsvpService = rsvpService;
    }

    @PostMapping("/events/{eventId}/pay")
    public RedirectView payForEvent(
            @PathVariable int eventId,
            @RequestParam String eventName,
            @RequestParam long priceCents,
            HttpSession session
    ) throws Exception {
        // must be signed in
        Object uid = session.getAttribute("userId");
        if (uid == null) {
            return new RedirectView("/login?redirectTo=/events/" + eventId);
        }

        // IMPORTANT: include eventId in success URL so we can RSVP
        String successUrl = baseUrl + "/events/" + eventId + "/tickets?payment=success";
        String cancelUrl  = baseUrl + "/events/" + eventId + "?payment=cancel";

        String checkoutUrl = paymentService.createCheckoutSession(eventName, priceCents, successUrl, cancelUrl);
        return new RedirectView(checkoutUrl);
    }

    /** Handles both paid success redirect and free ticket flow; writes RSVP then redirects to tickets page. */
    @GetMapping("/events/{eventId}/tickets")
    public RedirectView handleTicketResult(
            @PathVariable int eventId,
            @RequestParam(required = false) String payment,
            HttpSession session
    ) {
        Object uid = session.getAttribute("userId");
        if (uid == null) {
            return new RedirectView("/login?redirectTo=/events/" + eventId);
        }

        // Only create RSVP on success (paid) or when free button hits this endpoint
        if ("success".equalsIgnoreCase(payment) || payment == null) {
            long userId = (long) (uid instanceof Integer ? (Integer) uid : (Long) uid);
            rsvpService.ensureRsvp(userId, eventId);
        }

        // send user to their tickets page (or wherever you show success)
        return new RedirectView("/events/tickets?payment=success");
    }
}
