package au.edu.rmit.sept.webapp.club.models;

public class ClubModel {
    private int clubId;
    private String name;
    private String description;
    private String imageURL;

    // Getters and setters
    public int getClubId() { return clubId; }
    public void setClubId(int clubId) { this.clubId = clubId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getImageURL() { return imageURL; }
    public void setImageURL(String imageURL) { this.imageURL = imageURL; }
    
    public void addAttribute(String key, String value) {
    }
    
    public void setSearchContext(String context) {
        addAttribute("searchContext", context);
    }
}
