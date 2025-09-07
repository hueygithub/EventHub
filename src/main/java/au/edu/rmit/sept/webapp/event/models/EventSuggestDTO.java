package au.edu.rmit.sept.webapp.event.models;

import java.time.format.DateTimeFormatter;

public record EventSuggestDTO(Integer id, String name, String date, String location, String imageUrl) {
    private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("EEE, d MMM");
    public static EventSuggestDTO from(EventModel e) {
        String d = e.getDate() == null ? null : e.getDate().format(F);
        return new EventSuggestDTO(e.getEventId(), e.getName(), d, e.getLocation(), e.getImageUrl());
    }
}