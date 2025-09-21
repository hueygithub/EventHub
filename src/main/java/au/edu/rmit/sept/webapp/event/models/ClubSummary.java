package au.edu.rmit.sept.webapp.event.models;

/**
 * Model representing a summary of a club, including ID, name, and description.
 */
public class ClubSummary {
    private int clubId;
    private String name;
    private String description;

    /**
     * Gets the club ID.
     * @return clubId
     */
    public int getClubId() { return clubId; }
    /**
     * Sets the club ID.
     * @param clubId the club ID
     */
    public void setClubId(int clubId) { this.clubId = clubId; }
    /**
     * Gets the club name.
     * @return name
     */
    public String getName() { return name; }
    /**
     * Sets the club name.
     * @param name the club name
     */
    public void setName(String name) { this.name = name; }
    /**
     * Gets the club description.
     * @return description
     */
    public String getDescription() { return description; }
    /**
     * Sets the club description.
     * @param description the club description
     */
    public void setDescription(String description) { this.description = description; }
}
