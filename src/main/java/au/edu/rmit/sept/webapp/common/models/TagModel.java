package au.edu.rmit.sept.webapp.common.models;

/**
 * Model representing a tag entity, used for categorizing or labeling events or clubs.
 */
public class TagModel {
    private Long id;
    private String name;

    /**
     * Default constructor.
     */
    public TagModel() {}

    /**
     * Parameterized constructor.
     * @param id Tag ID
     * @param name Tag name
     */
    public TagModel(Long id, String name) {
        this.id = id;
        this.name = name;
    }

    /**
     * Gets the tag ID.
     * @return Tag ID
     */
    public Long getId() { return id; }
    /**
     * Sets the tag ID.
     * @param id Tag ID
     */
    public void setId(Long id) { this.id = id; }

    /**
     * Gets the tag name.
     * @return Tag name
     */
    public String getName() { return name; }
    /**
     * Sets the tag name.
     * @param name Tag name
     */
    public void setName(String name) { this.name = name; }
}