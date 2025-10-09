package au.edu.rmit.sept.webapp.api;

import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.services.EventService;
import au.edu.rmit.sept.webapp.event.services.RsvpService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

/**
 * Public REST API for listing events and submitting RSVPs
 * Extension task for the assignment
 */
@RestController
@RequestMapping("/api/public")
public class EventApiController {
    
    private final EventService eventService;
    private final RsvpService rsvpService;

    public EventApiController(EventService eventService, RsvpService rsvpService) {
        this.eventService = eventService;
        this.rsvpService = rsvpService;
    }

    /**
     * GET /api/public/events
     * List all active events (public endpoint)
     */
    @GetMapping("/events")
    public List<EventModel> getAllEvents(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String price,
            @RequestParam(required = false) String dates) {
        
        return eventService.searchEvents(query, category, price, dates);
    }

    /**
     * GET /api/public/events/{id}
     * Get specific event details (public endpoint)
     */
    @GetMapping("/events/{id}")
    public ResponseEntity<EventModel> getEvent(@PathVariable int id) {
        var eventDetail = eventService.getEventDetail(id);
        if (eventDetail != null && eventDetail.getEvent() != null) {
            return ResponseEntity.ok(eventDetail.getEvent());
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * POST /api/public/events/{id}/rsvp
     * Submit RSVP for an event (public endpoint)
     */
    @PostMapping("/events/{id}/rsvp")
    public ResponseEntity<Map<String, Object>> submitRsvp(
            @PathVariable int id,
            @RequestBody RsvpRequest request) {
        
        try {
            // Validate request
            if (request.getUserId() == null || request.getQuantity() == null || request.getQuantity() <= 0) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "Invalid request. userId and quantity (positive) are required."));
            }

            // Check if event exists
            var eventDetail = eventService.getEventDetail(id);
            if (eventDetail == null || eventDetail.getEvent() == null) {
                return ResponseEntity.notFound().build();
            }

            // Check capacity
            int availableCapacity = eventService.getAvailableCapacity(id);
            if (availableCapacity < request.getQuantity()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "Insufficient capacity. Available: " + availableCapacity));
            }

            // Submit RSVP
            rsvpService.purchaseTickets(request.getUserId(), id, request.getQuantity());
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "RSVP submitted successfully",
                "eventId", id,
                "quantity", request.getQuantity()
            ));

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                .body(Map.of("error", "Failed to submit RSVP: " + e.getMessage()));
        }
    }

    /**
     * Request DTO for RSVP submission
     */
    public static class RsvpRequest {
        private Long userId;
        private Integer quantity;

        // Constructors
        public RsvpRequest() {}

        public RsvpRequest(Long userId, Integer quantity) {
            this.userId = userId;
            this.quantity = quantity;
        }

        // Getters and setters
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
    }
}
