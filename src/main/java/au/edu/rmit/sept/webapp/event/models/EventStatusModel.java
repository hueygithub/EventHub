
/**
 * Enum representing the status of an event.
 * Possible values: ACTIVE, CANCELLED, DELETED.
 */
package au.edu.rmit.sept.webapp.event.models;

/**
 * Event status enum.
 */
public enum EventStatusModel {
    /** Event is active and available. */
    ACTIVE,
    /** Event has been cancelled. */
    CANCELLED,
    /** Event has been deleted. */
    DELETED
}