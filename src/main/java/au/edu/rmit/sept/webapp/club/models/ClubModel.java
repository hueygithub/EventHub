
/**
 * Model representing a club entity for the web application.
 * Includes club ID, name, description, and image URL.
 */
package au.edu.rmit.sept.webapp.club.models;

public class ClubModel {
    private int clubId;
    private String name;
    private String description;
    private String imageURL;
    // Whether the current user is an organiser of this club (contextual)
    private Boolean organizer;

    /**
     * Gets the club ID.
     * @return club ID
     */
    public int getClubId() { return clubId; }

    /**
     * Sets the club ID.
     * @param clubId club ID
     */
    public void setClubId(int clubId) { this.clubId = clubId; }

    /**
     * Gets the club name.
     * @return club name
     */
    public String getName() { return name; }

    /**
     * Sets the club name.
     * @param name club name
     */
    public void setName(String name) { this.name = name; }

    /**
     * Gets the club description.
     * @return club description
     */
    public String getDescription() { return description; }

    /**
     * Sets the club description.
     * @param description club description
     */
    public void setDescription(String description) { this.description = description; }

    /**
     * Gets the club image URL.
     * @return image URL
     */
    public String getImageURL() { return imageURL; }

    /**
     * Sets the club image URL.
     * @param imageURL image URL
     */
    public void setImageURL(String imageURL) { this.imageURL = imageURL; }

    // Organizer flag (optional)
    public Boolean isOrganizer() { return organizer != null && organizer; }
    public void setOrganizer(Boolean organizer) { this.organizer = organizer; }

    /**
     * (Stub) Adds an attribute to the club model. Not implemented.
     * @param key Attribute key
     * @param value Attribute value
     */
    public void addAttribute(String key, String value) {
    }

    /**
     * (Stub) Sets the search context for the club model. Not implemented.
     * @param context Search context
     */
    public void setSearchContext(String context) {
        addAttribute("searchContext", context);
    }
}
