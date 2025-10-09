
/**
 * View model for event detail pages.
 * Contains event, tags, club, club members, related events, and map embed URL.
 */
package au.edu.rmit.sept.webapp.event.models;

import au.edu.rmit.sept.webapp.club.models.ClubModel;

import java.util.List;

public class EventDetailVM {
    private EventModel event;
    private List<String> tags;
    private ClubModel club;
    private int clubMembers;
    private List<EventModel> moreEvents;
    private String mapEmbedUrl;


    /**
     * Gets the event model for this view.
     * @return EventModel
     */
    public EventModel getEvent() { return event; }

    /**
     * Sets the event model for this view.
     * @param event EventModel
     */
    public void setEvent(EventModel event) { this.event = event; }

    /**
     * Gets the list of tags for the event.
     * @return List of tag strings
     */
    public List<String> getTags() { return tags; }

    /**
     * Sets the list of tags for the event.
     * @param tags List of tag strings
     */
    public void setTags(List<String> tags) { this.tags = tags; }

    /**
     * Gets the club associated with the event.
     * @return ClubModel
     */
    public ClubModel getClub() { return club; }

    /**
     * Sets the club associated with the event.
     * @param club ClubModel
     */
    public void setClub(ClubModel club) { this.club = club; }

    /**
     * Gets the number of club members.
     * @return Number of club members
     */
    public int getClubMembers() { return clubMembers; }

    /**
     * Sets the number of club members.
     * @param clubMembers Number of club members
     */
    public void setClubMembers(int clubMembers) { this.clubMembers = clubMembers; }

    /**
     * Gets the list of more events (related or upcoming).
     * @return List of EventModel
     */
    public List<EventModel> getMoreEvents() { return moreEvents; }

    /**
     * Sets the list of more events (related or upcoming).
     * @param moreEvents List of EventModel
     */
    public void setMoreEvents(List<EventModel> moreEvents) { this.moreEvents = moreEvents; }

    /**
     * Gets the map embed URL for the event location.
     * @return Map embed URL string
     */
    public String getMapEmbedUrl() { return mapEmbedUrl; }

    /**
     * Sets the map embed URL for the event location.
     * @param mapEmbedUrl Map embed URL string
     */
    public void setMapEmbedUrl(String mapEmbedUrl) { this.mapEmbedUrl = mapEmbedUrl; }
}
