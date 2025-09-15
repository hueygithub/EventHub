package au.edu.rmit.sept.webapp.event.models;

import au.edu.rmit.sept.webapp.club.models.ClubModel;

import java.util.List;

public class EventDetailVM {
    private EventModel event;
    private List<String> tags;
    private ClubModel club; // <-- use ClubModel
    private int clubMembers;
    private List<EventModel> moreEvents;
    private String mapEmbedUrl;

    public EventModel getEvent() { return event; }
    public void setEvent(EventModel event) { this.event = event; }
    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }
    public ClubModel getClub() { return club; }
    public void setClub(ClubModel club) { this.club = club; }
    public int getClubMembers() { return clubMembers; }
    public void setClubMembers(int clubMembers) { this.clubMembers = clubMembers; }
    public List<EventModel> getMoreEvents() { return moreEvents; }
    public void setMoreEvents(List<EventModel> moreEvents) { this.moreEvents = moreEvents; }
    public String getMapEmbedUrl() { return mapEmbedUrl; }
    public void setMapEmbedUrl(String mapEmbedUrl) { this.mapEmbedUrl = mapEmbedUrl; }
}
