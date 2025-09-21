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
    private String location;
    private Integer capacity;
    private BigDecimal price;
    private EventStatusModel status;
    private String imageUrl;

    // Indicates if the current user has RSVPed to this event (for profile page context)
    private Boolean userRsvped;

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

    public Boolean getUserRsvped() { return userRsvped; }
    public void setUserRsvped(Boolean userRsvped) { this.userRsvped = userRsvped; }
}
