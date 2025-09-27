
/**
 * Entity model representing a user.
 * Maps to the User table in the database.
 */
package au.edu.rmit.sept.webapp.user.models;

import jakarta.persistence.*;

@Entity
<<<<<<< HEAD
@Table(name = "Users")
=======
@Table(name = "users")
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
public class UserModel {

    /** Unique identifier for the user (primary key). */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "UserID")
    private Long userId;


    /** Name of the user. */
    @Column(name = "Name")
    private String name;


    /** Email address of the user (unique). */
    @Column(name = "Email", unique = true)
    private String email;


    /** Hashed password of the user. */
    @Column(name = "Password")
    private String password;


    /** URL to the user's profile image. */
    @Column(name = "ImageURL")
    private String imageURL;


    // Getters and setters

    /**
     * Gets the user ID.
     * @return User ID
     */
    public Long getUserId() { return userId; }

    /**
     * Sets the user ID.
     * @param userId User ID
     */
    public void setUserId(Long userId) { this.userId = userId; }

    /**
     * Gets the user's name.
     * @return User name
     */
    public String getName() { return name; }

    /**
     * Sets the user's name.
     * @param name User name
     */
    public void setName(String name) { this.name = name; }

    /**
     * Gets the user's email address.
     * @return User email
     */
    public String getEmail() { return email; }

    /**
     * Sets the user's email address.
     * @param email User email
     */
    public void setEmail(String email) { this.email = email; }

    /**
     * Gets the user's hashed password.
     * @return User password
     */
    public String getPassword() { return password; }

    /**
     * Sets the user's hashed password.
     * @param password User password
     */
    public void setPassword(String password) { this.password = password; }

    /**
     * Gets the user's profile image URL.
     * @return Image URL
     */
    public String getImageURL() { return imageURL; }

    /**
     * Sets the user's profile image URL.
     * @param imageURL Image URL
     */
    public void setImageURL(String imageURL) { this.imageURL = imageURL; }
}
