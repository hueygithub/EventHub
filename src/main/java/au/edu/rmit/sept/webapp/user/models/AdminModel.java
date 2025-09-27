package au.edu.rmit.sept.webapp.user.models;

import jakarta.persistence.*;
import java.util.Objects;

@Entity
<<<<<<< HEAD
@Table(name = "Admins")
=======
@Table(
    name = "admin",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_admin_email", columnNames = "Email")
    }
)
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
public class AdminModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "AdminID")
    private Long adminId;

<<<<<<< HEAD
    @Column(name = "Name")
    private String name;

    @Column(name = "Email", unique = true)
=======
    @Column(name = "Name", nullable = false, length = 100)
    private String name;

    @Column(name = "Email", nullable = false, unique = true, length = 150)
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
    private String email;

    @Column(name = "Password", nullable = false, length = 255)
    private String password;

<<<<<<< HEAD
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
    public String getName() { return name; }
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
=======
    /** JPA needs a no-arg constructor. */
    public AdminModel() {}

    public AdminModel(String name, String email, String password) {
        this.name = name;
        this.email = email;
        this.password = password; // store hashed password only
    }

    public AdminModel(Long adminId, String name, String email, String password) {
        this.adminId = adminId;
        this.name = name;
        this.email = email;
        this.password = password; // store hashed password only
    }

    public Long getAdminId() {
        return adminId;
    }

    public void setAdminId(Long adminId) {
        this.adminId = adminId;
    }

    public String getName() {
        return name;
    }

    public AdminModel setName(String name) {
        this.name = name;
        return this;
    }

    public String getEmail() {
        return email;
    }

    public AdminModel setEmail(String email) {
        this.email = email;
        return this;
    }

    public String getPassword() {
        return password;
    }

    public AdminModel setPassword(String password) {
        this.password = password; // pass in an already-encoded value
        return this;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AdminModel that)) return false;
        // If IDs are set, compare by ID; else fall back to unique email
        if (adminId != null && that.adminId != null) {
            return Objects.equals(adminId, that.adminId);
        }
        return Objects.equals(email, that.email);
    }

    @Override
    public int hashCode() {
        // Prefer stable hash by ID if present; else by email
        return adminId != null ? Objects.hash(adminId) : Objects.hash(email);
    }

    @Override
    public String toString() {
        return "AdminModel{" +
                "adminId=" + adminId +
                ", name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", password='***hidden***'" +
                '}';
    }
}
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
