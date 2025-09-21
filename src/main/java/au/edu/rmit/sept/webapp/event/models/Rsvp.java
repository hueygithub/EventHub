
/**
 * Entity representing an RSVP (event attendance) record.
 * Maps a user to an event they have RSVPed for.
 * Enforces uniqueness on (UserID, EventID).
 */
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

  /**
   * Default constructor for JPA.
   */
  public Rsvp() {}

  /**
   * Constructs an RSVP for a user and event.
   * @param userId User ID
   * @param eventId Event ID
   */
  public Rsvp(Integer userId, Integer eventId) {
    this.userId = userId; this.eventId = eventId;
  }

  /**
   * Gets the RSVP ID (primary key).
   * @return RSVP ID
   */
  public Integer getId() { return id; }

  /**
   * Gets the user ID for this RSVP.
   * @return User ID
   */
  public Integer getUserId() { return userId; }

  /**
   * Gets the event ID for this RSVP.
   * @return Event ID
   */
  public Integer getEventId() { return eventId; }
}
