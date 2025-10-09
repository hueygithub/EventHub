
/**
 * Data Transfer Object (DTO) for suggesting events.
 * Contains event ID, name, formatted date, location, and image URL.
 */
package au.edu.rmit.sept.webapp.event.models;

import java.time.format.DateTimeFormatter;

/**
 * Record representing a suggested event for search/autocomplete.
 * @param id Event ID
 * @param name Event name
 * @param date Formatted event date (e.g., "Mon, 1 Jan")
 * @param location Event location
 * @param imagePath Event image path (derived)
 */
public record EventSuggestDTO(Integer id, String name, String date, String location, String imagePath) {
    private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("EEE, d MMM");

    /**
     * Creates an EventSuggestDTO from an EventModel instance.
     * @param e EventModel object
     * @return EventSuggestDTO with formatted date
     */
    public static EventSuggestDTO from(EventModel e) {
        String d = e.getDate() == null ? null : e.getDate().format(F);
        String path = (e.getEventId() == null) ? null : ("/events/" + e.getEventId() + "/image");
        return new EventSuggestDTO(e.getEventId(), e.getName(), d, e.getLocation(), path);
    }
}