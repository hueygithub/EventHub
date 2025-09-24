
/**
 * Entity model representing the association between a user and a club.
 * Maps to the UserClub table in the database.
 */
package au.edu.rmit.sept.webapp.user.models;

import jakarta.persistence.*;
import java.io.Serializable;

@Entity
@Table(name = "userclub")
public class UserClubModel {

    /** Composite primary key for UserClub (userId, clubId). */
    @EmbeddedId
    private UserClubId id;


    /** Status of the user's membership in the club. */
    @Column(name = "Status")
    private String status;


    // Getters and setters

    /**
     * Gets the composite key (userId, clubId).
     * @return UserClubId
     */
    public UserClubId getId() { return id; }

    /**
     * Sets the composite key (userId, clubId).
     * @param id UserClubId
     */
    public void setId(UserClubId id) { this.id = id; }

    /**
     * Gets the membership status.
     * @return Status string
     */
    public String getStatus() { return status; }

    /**
     * Sets the membership status.
     * @param status Status string
     */
    public void setStatus(String status) { this.status = status; }


    /**
     * Embeddable class representing the composite key for UserClub.
     */
    @Embeddable
    public static class UserClubId implements Serializable {
        /** User ID (part of composite key). */
        @Column(name = "UserID")
        private Long userId;

    /** Club ID (part of composite key). */
    @Column(name = "ClubID")
    private Integer clubId;

        // Getters, setters, equals, hashCode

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
         * Gets the club ID.
         * @return Club ID
         */
    public Integer getClubId() { return clubId; }

        /**
         * Sets the club ID.
         * @param clubId Club ID
         */
    public void setClubId(Integer clubId) { this.clubId = clubId; }

        /**
         * Checks equality based on userId and clubId.
         * @param o Object to compare
         * @return true if equal, false otherwise
         */
        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof UserClubId)) return false;
            UserClubId that = (UserClubId) o;
            return java.util.Objects.equals(userId, that.userId) && java.util.Objects.equals(clubId, that.clubId);
        }

        /**
         * Generates hash code based on userId and clubId.
         * @return hash code
         */
        @Override
        public int hashCode() {
            return java.util.Objects.hash(userId, clubId);
        }
    }
}