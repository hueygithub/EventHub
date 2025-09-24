// src/main/java/au/edu/rmit/sept/webapp/club/dto/PendingOrganizerRequest.java
package au.edu.rmit.sept.webapp.club.models;

public record PendingOrganizerRequest(
        Long userId,
        String userName,
        Integer clubId,
        String clubName
) {}
