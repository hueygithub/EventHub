

/**
 * Controller for handling event ticket payments and RSVP logic.
 * Supports both free and paid ticket flows, including capacity checks and redirects.
 */
package au.edu.rmit.sept.webapp.common.controllers;

import au.edu.rmit.sept.webapp.common.services.PaymentService;
import au.edu.rmit.sept.webapp.event.services.RsvpService;
import au.edu.rmit.sept.webapp.user.repositories.NotificationRepository;
import au.edu.rmit.sept.webapp.event.services.EventService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

import jakarta.servlet.http.HttpSession;

@Controller
public class PaymentController {


    /**
     * Shows the ticket confirmation page for free or paid tickets.
     * @param payment Payment status ("success" or other)
     * @return View name for ticket confirmation
     */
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
    private final EventService eventService;
    private final NotificationRepository notificationRepository;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;


    /**
     * Constructs a PaymentController with required services.
     * @param paymentService Service for payment processing
     * @param rsvpService Service for RSVP management
     * @param eventService Service for event management
     */
    public PaymentController(PaymentService paymentService, RsvpService rsvpService, EventService eventService, NotificationRepository notificationRepository) {
        this.paymentService = paymentService;
        this.rsvpService = rsvpService;
        this.eventService = eventService;
        this.notificationRepository = notificationRepository;
    }


    /**
     * Handles payment for an event (paid ticket flow).
     * Checks user authentication and event capacity, then redirects to payment provider.
     * @param eventId Event ID
     * @param eventName Name of the event
     * @param priceCents Price per ticket in cents
     * @param quantity Number of tickets requested
     * @param session HTTP session for user authentication
     * @return RedirectView to payment or error page
     * @throws Exception if payment fails
     */
    @PostMapping("/events/{eventId}/pay")
    public RedirectView payForEvent(
            @PathVariable int eventId,
            @RequestParam String eventName,
            @RequestParam long priceCents,
            @RequestParam(name = "quantity", defaultValue = "1") int quantity,
            HttpSession session
    ) throws Exception {
        // must be signed in
        Object uid = session.getAttribute("userId");
        if (uid == null) {
            return new RedirectView("/login?redirectTo=/events/" + eventId);
        }

        // Check available capacity
        int available = eventService.getAvailableCapacity(eventId);
        if (quantity > available) {
            // Optionally, pass a message or show a custom error page
            return new RedirectView("/events/tickets?payment=fail&reason=capacity");
        }

        // Pass quantity as a parameter in the success URL
        String successUrl = baseUrl + "/events/" + eventId + "/tickets?payment=success&quantity=" + quantity;
        String cancelUrl  = baseUrl + "/events/" + eventId + "?payment=cancel";
        long totalPriceCents = priceCents * quantity;
        String checkoutUrl = paymentService.createCheckoutSession(eventName, totalPriceCents, successUrl, cancelUrl);
        return new RedirectView(checkoutUrl);
    }


    /**
     * Handles both paid success redirect and free ticket flow.
     * Writes RSVP(s) and decrements event capacity, then redirects to tickets page.
     * @param eventId Event ID
     * @param payment Payment status ("success" or null)
     * @param quantity Number of tickets
     * @param session HTTP session for user authentication
     * @return RedirectView to ticket confirmation or error page
     */
    @GetMapping("/events/{eventId}/tickets")
    public RedirectView handleTicketResult(
            @PathVariable int eventId,
            @RequestParam(required = false) String payment,
            @RequestParam(name = "quantity", defaultValue = "1") int quantity,
            HttpSession session
    ) {
        Object uid = session.getAttribute("userId");
        if (uid == null) {
            return new RedirectView("/login?redirectTo=/events/" + eventId);
        }

        // Only create RSVP(s) on success (paid) or when free button hits this endpoint
        if ("success".equalsIgnoreCase(payment) || payment == null) {
            int available = eventService.getAvailableCapacity(eventId);
            if (quantity > available) {
                return new RedirectView("/events/tickets?payment=fail&reason=capacity");
            }
            long userId = (long) (uid instanceof Integer ? (Integer) uid : (Long) uid);
            for (int i = 0; i < quantity; i++) rsvpService.ensureRsvp(userId, eventId);
            // Decrement event capacity
            eventService.decrementCapacity(eventId, quantity);

            // Notify the user of RSVP confirmation/payment success
            try {
                String eventName = eventService.getEventDetail(eventId).getEvent().getName();
                String msg = (eventName == null || eventName.isBlank())
                        ? "Your tickets were confirmed."
                        : "Your tickets for '" + eventName + "' were confirmed.";
                notificationRepository.create("rsvp_confirmed", msg, userId);
            } catch (Exception ignored) { }
        }
        return new RedirectView("/events/tickets?payment=success&quantity=" + quantity);
    }
}
