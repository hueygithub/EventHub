
/**
 * Model representing an event and its attributes.
 * Includes event details, status, images, and RSVP/ticket info.
 */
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


    /**
     * Gets the event ID.
     * @return Event ID
     */
    public Integer getEventId() { return eventId; }

    /**
     * Sets the event ID.
     * @param eventId Event ID
     */
    public void setEventId(Integer eventId) { this.eventId = eventId; }

    /**
     * Gets the organiser's user ID.
     * @return Organiser user ID
     */
    public Integer getOrganiser() { return organiser; }

    /**
     * Sets the organiser's user ID.
     * @param organiser Organiser user ID
     */
    public void setOrganiser(Integer organiser) { this.organiser = organiser; }

    /**
     * Gets the event name.
     * @return Event name
     */
    public String getName() { return name; }

    /**
     * Sets the event name.
     * @param name Event name
     */
    public void setName(String name) { this.name = name; }

    /**
     * Gets the event description.
     * @return Event description
     */
    public String getDescription() { return description; }

    /**
     * Sets the event description.
     * @param description Event description
     */
    public void setDescription(String description) { this.description = description; }

    /**
     * Gets the event date and time.
     * @return Event date/time
     */
    public LocalDateTime getDate() { return date; }

    /**
     * Sets the event date and time.
     * @param date Event date/time
     */
    public void setDate(LocalDateTime date) { this.date = date; }

    /**
     * Gets the formatted event date/time string.
     * @return Formatted date/time string
     */
    public String getDateTime() { return dateTime; }

    /**
     * Sets the formatted event date/time string.
     * @param dateTime Formatted date/time string
     */
    public void setDateTime(String dateTime) { this.dateTime = dateTime; }

    /**
     * Gets the QR code for the event.
     * @return QR code string
     */
    public String getQrCode() { return qrCode; }

    /**
     * Sets the QR code for the event.
     * @param qrCode QR code string
     */
    public void setQrCode(String qrCode) { this.qrCode = qrCode; }

    /**
     * Gets the ticket type for the event.
     * @return Ticket type string
     */
    public String getTicketType() { return ticketType; }

    /**
     * Sets the ticket type for the event.
     * @param ticketType Ticket type string
     */
    public void setTicketType(String ticketType) { this.ticketType = ticketType; }

    /**
     * Gets the event location.
     * @return Location string
     */
    public String getLocation() { return location; }

    /**
     * Sets the event location.
     * @param location Location string
     */
    public void setLocation(String location) { this.location = location; }

    /**
     * Gets the event capacity.
     * @return Capacity (number of tickets)
     */
    public Integer getCapacity() { return capacity; }

    /**
     * Sets the event capacity.
     * @param capacity Capacity (number of tickets)
     */
    public void setCapacity(Integer capacity) { this.capacity = capacity; }

    /**
     * Gets the event price.
     * @return Price as BigDecimal
     */
    public BigDecimal getPrice() { return price; }

    /**
     * Sets the event price.
     * @param price Price as BigDecimal
     */
    public void setPrice(BigDecimal price) { this.price = price; }

    /**
     * Gets the event status model.
     * @return EventStatusModel
     */
    public EventStatusModel getStatus() { return status; }

    /**
     * Sets the event status model.
     * @param status EventStatusModel
     */
    public void setStatus(EventStatusModel status) { this.status = status; }

    /**
     * Gets the event image URL.
     * @return Image URL string
     */
    public String getImageUrl() { return imageUrl; }

    /**
     * Sets the event image URL.
     * @param imageUrl Image URL string
     */
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    /**
     * For Thymeleaf compatibility: getImage() returns image if set, else imageUrl.
     * @return Image string (legacy or imageUrl)
     */
    public String getImage() {
        return (image != null && !image.isBlank()) ? image : imageUrl;
    }

    /**
     * Sets the event image (legacy field).
     * @param image Image string
     */
    public void setImage(String image) { this.image = image; }

    /**
     * Gets whether the current user has RSVPed to this event.
     * @return true if user RSVPed, false otherwise
     */
    public Boolean getUserRsvped() { return userRsvped; }

    /**
     * Sets whether the current user has RSVPed to this event.
     * @param userRsvped true if user RSVPed, false otherwise
     */
    public void setUserRsvped(Boolean userRsvped) { this.userRsvped = userRsvped; }

    /**
     * Gets the quantity of tickets for this event (for profile/tickets page).
     * @return Ticket quantity
     */
    public Integer getQuantity() { return quantity; }

    /**
     * Sets the quantity of tickets for this event (for profile/tickets page).
     * @param quantity Ticket quantity
     */
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
}
