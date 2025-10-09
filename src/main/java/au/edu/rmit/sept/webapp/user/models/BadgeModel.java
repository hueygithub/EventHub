
/**
 * Entity model representing a user badge.
 * Maps to the Badge table in the database.
 */
package au.edu.rmit.sept.webapp.user.models;

import jakarta.persistence.*;

@Entity
@Table(name = "Badge")
public class BadgeModel {


    /** Unique identifier for the badge (primary key). */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "BadgeID")
    private Long id;


    /** Name of the badge. */
    @Column(name = "Name", nullable = false, length = 100)
    private String name;


    /** Description of the badge. */
    @Column(name = "Description")
    private String description;


    /** URL to the badge image. */
    @Column(name = "ImageURL", length = 512)
    private String imageURL;


    // --- Constructors ---

    /**
     * Default constructor for JPA.
     */
    public BadgeModel() {}

    /**
     * Constructs a BadgeModel with all fields except id.
     * @param name Name of the badge
     * @param description Description of the badge
     * @param imageURL URL to the badge image
     */
    public BadgeModel(String name, String description, String imageURL) {
        this.name = name;
        this.description = description;
        this.imageURL = imageURL;
    }


    // --- Getters & Setters ---

    /**
     * Gets the badge ID.
     * @return Badge ID
     */
    public Long getId() {
        return id;
    }

    /**
     * Sets the badge ID.
     * @param id Badge ID
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Gets the badge name.
     * @return Badge name
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the badge name.
     * @param name Badge name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Gets the badge description.
     * @return Badge description
     */
    public String getDescription() {
        return description;
    }

    /**
     * Sets the badge description.
     * @param description Badge description
     */
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * Gets the badge image URL.
     * @return Badge image URL
     */
    public String getImageURL() {
        return imageURL;
    }

    /**
     * Sets the badge image URL.
     * @param imageURL Badge image URL
     */
    public void setImageURL(String imageURL) {
        this.imageURL = imageURL;
    }


    // --- Utility ---

    /**
     * Returns a string representation of the BadgeModel.
     * @return String representation
     */
    @Override
    public String toString() {
        return "BadgeModel{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                ", imageURL='" + imageURL + '\'' +
                '}';
    }
}
