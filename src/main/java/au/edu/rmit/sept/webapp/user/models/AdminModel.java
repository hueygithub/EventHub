package au.edu.rmit.sept.webapp.user.models;

import jakarta.persistence.*;

/**
 * Entity representing an admin user in the system.
 */
@Entity
@Table(name = "Admin")
public class AdminModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "AdminID")
    private Long adminId;

    @Column(name = "Name")
    private String name;

    @Column(name = "Email", unique = true)
    private String email;

    @Column(name = "Password")
    private String password;

    // Getters and setters
    /**
     * Gets the admin ID.
     * @return adminId
     */
    public Long getAdminId() { return adminId; }
    /**
     * Sets the admin ID.
     * @param adminId the admin ID
     */
    public void setAdminId(Long adminId) { this.adminId = adminId; }
    /**
     * Gets the admin name.
     * @return name
     */
    public String getName() { return name; }
    /**
     * Sets the admin name.
     * @param name the admin name
     */
    public void setName(String name) { this.name = name; }
    /**
     * Gets the admin email.
     * @return email
     */
    public String getEmail() { return email; }
    /**
     * Sets the admin email.
     * @param email the admin email
     */
    public void setEmail(String email) { this.email = email; }
    /**
     * Gets the admin password.
     * @return password
     */
    public String getPassword() { return password; }
    /**
     * Sets the admin password.
     * @param password the admin password
     */
    public void setPassword(String password) { this.password = password; }
}