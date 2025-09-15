package au.edu.rmit.sept.webapp.user.models;

import jakarta.persistence.*;
import java.io.Serializable;

@Entity
@Table(name = "UserClub")
public class UserClubModel {
    @EmbeddedId
    private UserClubId id;

    @Column(name = "Status")
    private String status;

    // Getters and setters
    public UserClubId getId() { return id; }
    public void setId(UserClubId id) { this.id = id; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    @Embeddable
    public static class UserClubId implements Serializable {
        @Column(name = "UserID")
        private Long userId;

        @Column(name = "ClubID")
        private Long clubId;

        // Getters, setters, equals, hashCode
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public Long getClubId() { return clubId; }
        public void setClubId(Long clubId) { this.clubId = clubId; }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof UserClubId)) return false;
            UserClubId that = (UserClubId) o;
            return userId.equals(that.userId) && clubId.equals(that.clubId);
        }
        @Override
        public int hashCode() {
            return java.util.Objects.hash(userId, clubId);
        }
    }
}