
/**
 * Model representing detailed information about a club.
 * Includes club ID, name, and description.
 */
package au.edu.rmit.sept.webapp.club.models;

public class ClubDetails {
    private int clubId;
    private String name;
    private String description;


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

}

