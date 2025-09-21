// src/main/java/au/edu/rmit/sept/webapp/event/models/Rsvp.java
package au.edu.rmit.sept.webapp.event.models;

import jakarta.persistence.*;

@Entity
@Table(name = "RSVP", uniqueConstraints = {
  @UniqueConstraint(name = "unique_user_event", columnNames = {"UserID", "EventID"})
})
public class Rsvp {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "RSVPID")
  private Integer id;

  @Column(name = "UserID", nullable = false)
  private Integer userId;

  @Column(name = "EventID", nullable = false)
  private Integer eventId;

  public Rsvp() {}
  public Rsvp(Integer userId, Integer eventId) {
    this.userId = userId; this.eventId = eventId;
  }
  public Integer getId() { return id; }
  public Integer getUserId() { return userId; }
  public Integer getEventId() { return eventId; }
}
