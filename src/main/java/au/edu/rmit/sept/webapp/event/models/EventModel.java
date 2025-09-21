package au.edu.rmit.sept.webapp.event.models;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Event Attributes
public class EventModel {
    private Integer eventId;
    private Integer organiser;
    private String name;
    private String description;
    private LocalDateTime date;
    private String dateTime; // for formatted date/time string
    private String qrCode;
    private String ticketType;
    private String location;
    private Integer capacity;
    private BigDecimal price;
    private EventStatusModel status;
    private String imageUrl;
    private String image; // legacy, fallback to imageUrl if null

    // Indicates if the current user has RSVPed to this event (for profile page context)
    private Boolean userRsvped;

    private Integer quantity;

    public Integer getEventId() { return eventId; }
    public void setEventId(Integer eventId) { this.eventId = eventId; }

    public Integer getOrganiser() { return organiser; }
    public void setOrganiser(Integer organiser) { this.organiser = organiser; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }


    public LocalDateTime getDate() { return date; }
    public void setDate(LocalDateTime date) { this.date = date; }

    public String getDateTime() { return dateTime; }
    public void setDateTime(String dateTime) { this.dateTime = dateTime; }

    public String getQrCode() { return qrCode; }
    public void setQrCode(String qrCode) { this.qrCode = qrCode; }

    public String getTicketType() { return ticketType; }
    public void setTicketType(String ticketType) { this.ticketType = ticketType; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public EventStatusModel getStatus() { return status; }
    public void setStatus(EventStatusModel status) { this.status = status; }


    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    /**
     * For Thymeleaf compatibility: getImage() returns image if set, else imageUrl.
     */
    public String getImage() {
        return (image != null && !image.isBlank()) ? image : imageUrl;
    }
    public void setImage(String image) { this.image = image; }
    // Ensure all required fields for tickets.html have getters/setters
    // Already present: name, description, date, dateTime, qrCode, ticketType, location, quantity
    // Add missing if any

    public Boolean getUserRsvped() { return userRsvped; }
    public void setUserRsvped(Boolean userRsvped) { this.userRsvped = userRsvped; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
}
