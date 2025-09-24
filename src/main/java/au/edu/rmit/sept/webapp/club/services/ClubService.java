package au.edu.rmit.sept.webapp.club.services;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.models.PendingOrganizerRequest;
import au.edu.rmit.sept.webapp.club.repositories.ClubRepository;
import au.edu.rmit.sept.webapp.user.repositories.UserClubRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class ClubService {

    private final ClubRepository clubRepository;
    private final UserClubRepository userClubRepository;

    public ClubService(ClubRepository clubRepository,
                       UserClubRepository userClubRepository) {
        this.clubRepository = clubRepository;
        this.userClubRepository = userClubRepository;
    }

    /* ------------------------- Pending organiser requests ------------------------- */

    /** Returns all pending organiser requests as DTOs. */
    @Transactional(readOnly = true)
    public List<PendingOrganizerRequest> getPendingOrganizers() {
        return userClubRepository.findPendingOrganizerRows().stream()
                .map(r -> new PendingOrganizerRequest(
                        ((Number) r[0]).longValue(),   // userId
                        (String) r[1],                 // userName
                        ((Number) r[2]).intValue(),    // clubId
                        (String) r[3]                  // clubName
                ))
                .toList();
    }

    /** Approve: set userclub.status -> 'organiser' and (optionally) activate club if pending. */
    @Transactional
    public void approveOrganizer(Long userId, int clubId) {
        int updated = userClubRepository.updateStatus(userId, clubId, "organiser");
        if (updated > 0) {
            // If you maintain club.Status = 'pending' until the first organiser is approved:
            clubRepository.updateClubStatusIfPending(clubId, "active");
            // Award organiser badge to the user for this club
            clubRepository.awardOrganizerBadge(userId, clubId);
        } else {
            // optional: handle not-found pending row
            // throw new IllegalStateException("Pending organiser request not found.");
        }
    }

    /** Reject: delete pending row; if nothing deleted, fall back to 'member'. */
    @Transactional
    public void rejectOrganizer(Long userId, int clubId) {
        int deleted = userClubRepository.deletePending(userId, clubId);
        if (deleted == 0) {
            userClubRepository.updateStatus(userId, clubId, "member");
        }
    }

    /* ------------------------------ Club creation & organiser requests ------------------------------ */

    /** Create a club with status 'pending' and return new ClubID. */
    public int createClubPending(String name, String description) {
        return clubRepository.insertClubPending(name, description);
    }

    /** Add user to club with status 'pendingorganiser'. */
    public void addUserAsPendingOrganiser(Long userId, int clubId) {
        clubRepository.addUserToClubWithStatus(userId, clubId, "pendingorganiser");
    }

    /* ------------------------------------ Membership ------------------------------------ */

    /** Unenrol user from club. */
    public boolean unenrollClub(Long userId, int clubId) {
        if (userId == null) return false;
        return clubRepository.removeUserFromClub(userId, clubId);
    }

    /** Check if user is a member of a club. */
    public boolean isUserMemberOfClub(Long userId, int clubId) {
        return clubRepository.isUserMemberOfClub(userId, clubId);
    }

    /** Join club if not already a member. */
    public boolean joinClub(Long userId, int clubId) {
        if (clubRepository.isUserMemberOfClub(userId, clubId)) return false;
        clubRepository.addUserToClub(userId, clubId);
        return true;
    }

    /* ------------------------------------- Queries ------------------------------------- */

    public List<ClubModel> getAllClubs() {
        return clubRepository.findAll();
    }

    public ClubModel getClubById(int id) {
        return clubRepository.findById(id);
    }

    public List<ClubModel> searchClubs(String q, String category) {
        return clubRepository.search(q, category);
    }

    /** For autocomplete UIs (you already return Map<String,Object> here). */
    public List<Map<String, Object>> suggestClubs(String q) {
        return clubRepository.suggestClubs(q);
    }

    public List<ClubModel> getClubsForUser(Long userId) {
        if (userId == null) return List.of();
        return clubRepository.findClubsForUser(userId);
    }
}
