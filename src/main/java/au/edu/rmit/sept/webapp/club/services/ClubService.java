
/**
 * Service layer for club-related business logic.
 * Handles club membership, search, and suggestions.
 */
package au.edu.rmit.sept.webapp.club.services;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.repositories.ClubRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;

@Service
public class ClubService {

    /**
     * Gets all pending organizer requests (userclub.Status = 'pendingorganiser').
     */
    public List<Map<String, Object>> getPendingOrganizers() {
        return clubRepository.findPendingOrganizers();
    }

    /**
     * Approves a pending organizer request.
     */
    public void approveOrganizer(Long userId, int clubId) {
        clubRepository.updateUserclubStatus(userId, clubId, "organiser");
        clubRepository.updateClubStatusIfPending(clubId, "active");
    }

    /**
     * Rejects a pending organizer request (removes the userclub row).
     */
    public void rejectOrganizer(Long userId, int clubId) {
        clubRepository.removeUserFromClub(userId, clubId);
    }

    /**
     * Creates a new club with status 'pending'.
     * @return the new club's ID
     */
    public int createClubPending(String name, String description) {
        return clubRepository.insertClubPending(name, description);
    }

    /**
     * Adds a user as a pending organiser for a club.
     */
    public void addUserAsPendingOrganiser(Long userId, int clubId) {
        clubRepository.addUserToClubWithStatus(userId, clubId, "pendingorganiser");
    }
    private final ClubRepository clubRepository;


    /**
     * Constructs a ClubService with the required ClubRepository.
     * @param clubRepository Repository for club data access
     */
    public ClubService(ClubRepository clubRepository) {
        this.clubRepository = clubRepository;
    }


    /**
     * Unenrolls a user from a club.
     * @param userId User ID
     * @param clubId Club ID
     * @return true if user was removed, false otherwise
     */
    public boolean unenrollClub(Long userId, int clubId) {
        if (userId == null) return false;
        return clubRepository.removeUserFromClub(userId, clubId);
    }


    /**
     * Gets all clubs.
     * @return List of all clubs
     */
    public List<ClubModel> getAllClubs() {
        return clubRepository.findAll();
    }


    /**
     * Gets a club by its ID.
     * @param id Club ID
     * @return ClubModel for the given ID
     */
    public ClubModel getClubById(int id) {
        return clubRepository.findById(id);
    }


    /**
     * Searches for clubs by query and category.
     * @param q Search query (name/description)
     * @param category Category filter (unused)
     * @return List of matching clubs
     */
    public List<ClubModel> searchClubs(String q, String category) {
        return clubRepository.search(q, category);
    }


    /**
     * Suggests clubs for autocomplete based on query string.
     * @param q Search query
     * @return List of club suggestions as maps
     */
    public List<Map<String, Object>> suggestClubs(String q) {
        return clubRepository.suggestClubs(q);
    }


    /**
     * Gets all clubs a user is a member of.
     * @param userId User ID
     * @return List of clubs for the user
     */
    public List<ClubModel> getClubsForUser(Long userId) {
        if (userId == null) return List.of();
        return clubRepository.findClubsForUser(userId);
    }


    /**
     * Checks if a user is a member of a club.
     * @param userId User ID
     * @param clubId Club ID
     * @return true if user is a member, false otherwise
     */
    public boolean isUserMemberOfClub(Long userId, int clubId) {
        return clubRepository.isUserMemberOfClub(userId, clubId);
    }

    /**
     * Joins a user to a club if not already a member.
     * @param userId User ID
     * @param clubId Club ID
     * @return true if user joined, false if already a member
     */
    public boolean joinClub(Long userId, int clubId) {
        if (clubRepository.isUserMemberOfClub(userId, clubId)) {
            return false;
        }
        clubRepository.addUserToClub(userId, clubId);
        return true;
    }
}
