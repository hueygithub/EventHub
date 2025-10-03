package au.edu.rmit.sept.webapp.event.models;

public class EventCalendar {
    private String name;
    private String date; // ISO format "yyyy-MM-dd"

    public EventCalendar(String name, String date) {
        this.name = name;
        this.date = date;
    }

    public String getName() { return name; }
    public String getDate() { return date; }
    
}
