package au.edu.rmit.sept.webapp.club.services;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.models.PendingOrganizerRequest;
import au.edu.rmit.sept.webapp.club.repositories.ClubRepository;
import au.edu.rmit.sept.webapp.user.repositories.UserClubRepository;
import au.edu.rmit.sept.webapp.user.repositories.NotificationRepository; // added
import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import au.edu.rmit.sept.webapp.event.repositories.RsvpRepository;
import au.edu.rmit.sept.webapp.club.repositories.PastEventGalleryRepository;
import au.edu.rmit.sept.webapp.club.models.PastEventGallery;
import au.edu.rmit.sept.webapp.club.models.PastEventImage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class ClubService {

    private final ClubRepository clubRepository;
    private final UserClubRepository userClubRepository;
    private final NotificationRepository notificationRepository; // added
    private final EventRepository eventRepository;
    private final RsvpRepository rsvpRepository;
    private final PastEventGalleryRepository pastEventGalleryRepository;

    public ClubService(ClubRepository clubRepository,
                       UserClubRepository userClubRepository,
                       NotificationRepository notificationRepository,
                       EventRepository eventRepository,
                       RsvpRepository rsvpRepository,
                       PastEventGalleryRepository pastEventGalleryRepository) { // added
        this.clubRepository = clubRepository;
        this.userClubRepository = userClubRepository;
        this.notificationRepository = notificationRepository; // assign
        this.eventRepository = eventRepository;
        this.rsvpRepository = rsvpRepository;
        this.pastEventGalleryRepository = pastEventGalleryRepository;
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
        clubRepository.addUserToClubWithStatus(userId, clubId, "organiser");
        clubRepository.updateClubStatusIfPending(clubId, "active");
        clubRepository.awardOrganizerBadge(userId, clubId);
        // Remove any RSVPs this user has for events of this club
        try {
            var eventIds = eventRepository.findEventIdsByClub(clubId);
            for (Integer eid : eventIds) {
                if (eid != null) {
                    boolean removed = rsvpRepository.delete(userId, eid);
                    if (removed) {
                        String eventName = null;
                        try { eventName = eventRepository.getEventNameById(eid); } catch (Exception ignored2) {}
                        String msg = (eventName == null || eventName.isBlank())
                                ? "Your tickets were removed because you became an organizer of the club that owns this event."
                                : "Your tickets for '" + eventName + "' were removed because you became an organizer of the club that owns this event.";
                        notificationRepository.create("tickets_removed", msg, userId);
                    }
                }
            }
        } catch (Exception ignored) { }
    // Notify the user their organiser request was approved
    try {
        String clubName = clubRepository.getClubNameById(clubId);
        String message = (clubName == null || clubName.isBlank())
            ? "Your organiser request was approved."
            : "You have been approved as an organiser for '" + clubName + "'.";
        notificationRepository.create("organiser_approved", message, userId);
    } catch (Exception ignored) { }
    }

    /** Reject: delete pending row; if nothing deleted, fall back to 'member'. */
    @Transactional
    public void rejectOrganizer(Long userId, int clubId) {
        int deleted = userClubRepository.deletePending(userId, clubId);
        if (deleted == 0) {
            clubRepository.updateUserclubStatus(userId, clubId, "member");
        }
        // Create a notification to inform the user of rejection
        // Fetch club name for a clearer message (lightweight query)
        String clubName = null;
        try {
            clubName = clubRepository.findById(clubId) != null ? clubRepository.findById(clubId).getName() : null;
        } catch (Exception ignored) { }
        String message = clubName == null ?
                "Your organiser request was rejected." :
                "Your request to become organiser for '" + clubName + "' was rejected.";
        notificationRepository.create("organiser_rejected", message, userId);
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

    /** Notify the requester that their club is pending admin approval. */
    public void notifyClubSubmission(Long userId, int clubId) {
        String clubName = clubRepository.getClubNameById(clubId);
        String msg = (clubName == null || clubName.isBlank())
                ? "Your club submission is pending approval."
                : "Your club '" + clubName + "' is pending approval.";
        notificationRepository.create("club_pending", msg, userId);
    }

    /* ------------------------------------ Membership ------------------------------------ */

    /** Unenrol user from club. */
    public boolean unenrollClub(Long userId, int clubId) {
        if (userId == null) return false;
        // Prevent organisers from leaving their club to avoid orphaning organiser role
        if (clubRepository.isUserOrganizerOfClub(userId, clubId)) {
            return false; // block
        }
        return clubRepository.removeUserFromClub(userId, clubId);
    }

    /** Check if user is a member of a club. */
    public boolean isUserMemberOfClub(Long userId, int clubId) {
        return clubRepository.isUserMemberOfClub(userId, clubId);
    }

    /** Check if user is an organiser of a club. */
    public boolean isUserOrganizerOfClub(Long userId, int clubId) {
        return clubRepository.isUserOrganizerOfClub(userId, clubId);
    }

    /** Join club if not already a member. */
    public boolean joinClub(Long userId, int clubId) {
        if (clubRepository.isUserMemberOfClub(userId, clubId)) return false;
        clubRepository.addUserToClub(userId, clubId);
        return true;
    }

    /** Return total number of members for this club (all statuses). */
    @Transactional(readOnly = true)
    public int countMembers(int clubId) {
        try {
            return eventRepository.countMembersForClub(clubId);
        } catch (Exception e) {
            return 0;
        }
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

    /** Search clubs excluding any that the given user already joined or organizes. */
    public List<ClubModel> searchClubsExcludingUser(String q, String category, long userId) {
        return clubRepository.searchExcludingUser(q, category, userId);
    }

    /** For autocomplete UIs (you already return Map<String,Object> here). */
    public List<Map<String, Object>> suggestClubs(String q) {
        return clubRepository.suggestClubs(q);
    }

    public List<ClubModel> getClubsForUser(Long userId) {
        if (userId == null) return List.of();
        return clubRepository.findClubsForUser(userId);
    }

    /* ------------------------------------- Updates ------------------------------------- */

    /**
     * Update club details (name, description) if user is organiser.
     * @return true if updated, false otherwise
     */
    @Transactional
    public boolean updateClubDetails(Long userId, int clubId, String name, String description) {
        if (userId == null) return false;
        // Authorize: must be organiser of this club
        if (!clubRepository.isUserOrganizerOfClub(userId, clubId)) return false;

        // Basic validation/normalization
        String nm = name == null ? null : name.trim();
        if (nm == null || nm.isEmpty()) return false;
        String desc = description == null ? null : description.trim();
        int rows = clubRepository.updateClubDetails(clubId, nm, desc);
        return rows > 0;
    }

    /**
     * Delete a club (soft delete) if user is organiser.
     * @return true if deleted, false otherwise
     */
    @Transactional
    public boolean deleteClub(Long userId, int clubId) {
        if (userId == null) return false;
        if (!clubRepository.isUserOrganizerOfClub(userId, clubId)) return false;
        // Soft delete the club
        int changed = clubRepository.softDeleteClub(clubId);
        if (changed <= 0) return false;

        // Gather club name for nicer messages (best-effort)
    String clubName = clubRepository.getClubNameById(clubId);

        // Collect all users who were members/organisers BEFORE removing memberships
        java.util.List<Long> userIds = java.util.Collections.emptyList();
        try { userIds = clubRepository.listMemberIdsByClub(clubId); } catch (Exception ignored) { }

        // Remove all memberships
        try { clubRepository.deleteAllMembershipsForClub(clubId); } catch (Exception ignored) { }

    // Remove organiser badge for this club from all users (and the badge if unused)
    try { clubRepository.removeOrganizerBadgeForClub(clubId); } catch (Exception ignored) { }

        // Notify affected users
        if (userIds != null && !userIds.isEmpty()) {
            String msg = clubName == null
                ? "A club you were a member of was deleted and you were removed."
                : "The club '" + clubName + "' was deleted and you were removed from it.";
            for (Long uid : userIds) {
                if (uid != null) {
                    notificationRepository.create("club_deleted", msg, uid);
                }
            }
        }

        return true;
    }

    /* --------------------------------- Images --------------------------------- */
    /** Store club image bytes and metadata. */
    @Transactional
    public void setClubImage(int clubId, byte[] data, String contentType, String filename) {
        if (data == null || data.length == 0) return;
        clubRepository.setClubImage(clubId, data, contentType, filename);
    }

    /** Fetch club image for streaming. */
    @Transactional(readOnly = true)
    public au.edu.rmit.sept.webapp.club.repositories.ClubRepository.ClubImage fetchClubImage(int clubId) {
        return clubRepository.fetchClubImage(clubId);
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public List<PastEventGallery> listPastGalleries(int clubId) {
        return pastEventGalleryRepository.findByClubId(clubId);
    }

    @org.springframework.transaction.annotation.Transactional
    public boolean createPastGallery(Long userId,
                                     int clubId,
                                     String title,
                                     java.util.List<org.springframework.web.multipart.MultipartFile> images,
                                     java.nio.file.Path rootUploadDir,
                                     String publicBaseUrl) {
        if (userId == null || !isUserOrganizerOfClub(userId, clubId)) return false;

        String t = (title == null) ? "" : title.trim();
        if (t.isEmpty()) return false;
        if (images == null || images.isEmpty()) return false;

        // Filter & validate files (jpg / png)
        java.util.List<org.springframework.web.multipart.MultipartFile> valid = new java.util.ArrayList<>();
        for (var f : images) {
            if (f == null || f.isEmpty()) continue;
            String name = f.getOriginalFilename();
            String ext = (name != null && name.lastIndexOf('.') >= 0) ? name.substring(name.lastIndexOf('.')).toLowerCase() : "";
            if (!ext.matches("\\.(jpg|jpeg|png)")) continue;
            valid.add(f);
        }
        if (valid.isEmpty()) return false;

        try {
            // Get extension of first file for cover path pre-computation
            String firstName = valid.get(0).getOriginalFilename();
            String firstExt = (firstName != null && firstName.lastIndexOf('.') >= 0)
                    ? firstName.substring(firstName.lastIndexOf('.')).toLowerCase() : ".jpg";

            // Temporarily insert gallery with a placeholder cover; will update after saving files
            String placeholderCover = "";
            Long galleryId = pastEventGalleryRepository.insertGallery(clubId, t, placeholderCover);
            if (galleryId == null) return false;

            java.nio.file.Path galleryDir = rootUploadDir
                    .resolve(String.valueOf(clubId))
                    .resolve(String.valueOf(galleryId));
            java.nio.file.Files.createDirectories(galleryDir);

            java.util.List<String> storedUrls = new java.util.ArrayList<>();
            int idx = 0;
            for (var f : valid) {
                String orig = f.getOriginalFilename();
                String ext = (orig != null && orig.lastIndexOf('.') >= 0) ? orig.substring(orig.lastIndexOf('.')).toLowerCase() : firstExt;
                // Defensive: enforce allowed
                if (!ext.matches("\\.(jpg|jpeg|png)")) ext = ".jpg";
                String filename = "img_" + idx + ext;
                java.nio.file.Path dest = galleryDir.resolve(filename);
                try (var in = f.getInputStream()) {
                    java.nio.file.Files.copy(in, dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
                storedUrls.add(publicBaseUrl + "/" + clubId + "/" + galleryId + "/" + filename);
                idx++;
            }
            if (storedUrls.isEmpty()) {
                // cleanup & abort
                try { java.nio.file.Files.deleteIfExists(galleryDir); } catch (Exception ignore) {}
                return false;
            }

            String coverUrl = storedUrls.get(0);
            pastEventGalleryRepository.updateCover(galleryId, coverUrl);

            java.util.List<PastEventImage> imgs = new java.util.ArrayList<>();
            int order = 0;
            for (String url : storedUrls) {
                imgs.add(new PastEventImage(galleryId, url, order++));
            }
            pastEventGalleryRepository.insertImages(galleryId, imgs);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
package au.edu.rmit.sept.webapp.club.services;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.models.PendingOrganizerRequest;
import au.edu.rmit.sept.webapp.club.repositories.ClubRepository;
import au.edu.rmit.sept.webapp.user.repositories.UserClubRepository;
import au.edu.rmit.sept.webapp.user.repositories.NotificationRepository; // added
import au.edu.rmit.sept.webapp.event.repositories.EventRepository;
import au.edu.rmit.sept.webapp.event.repositories.RsvpRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class ClubService {

    private final ClubRepository clubRepository;
    private final UserClubRepository userClubRepository;
    private final NotificationRepository notificationRepository; // added
    private final EventRepository eventRepository;
    private final RsvpRepository rsvpRepository;

    public ClubService(ClubRepository clubRepository,
                       UserClubRepository userClubRepository,
                       NotificationRepository notificationRepository,
                       EventRepository eventRepository,
                       RsvpRepository rsvpRepository) { // added params
        this.clubRepository = clubRepository;
        this.userClubRepository = userClubRepository;
        this.notificationRepository = notificationRepository; // assign
        this.eventRepository = eventRepository;
        this.rsvpRepository = rsvpRepository;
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
        clubRepository.addUserToClubWithStatus(userId, clubId, "organiser");
        clubRepository.updateClubStatusIfPending(clubId, "active");
        clubRepository.awardOrganizerBadge(userId, clubId);
        // Remove any RSVPs this user has for events of this club
        try {
            var eventIds = eventRepository.findEventIdsByClub(clubId);
            for (Integer eid : eventIds) {
                if (eid != null) {
                    boolean removed = rsvpRepository.delete(userId, eid);
                    if (removed) {
                        String eventName = null;
                        try { eventName = eventRepository.getEventNameById(eid); } catch (Exception ignored2) {}
                        String msg = (eventName == null || eventName.isBlank())
                                ? "Your tickets were removed because you became an organizer of the club that owns this event."
                                : "Your tickets for '" + eventName + "' were removed because you became an organizer of the club that owns this event.";
                        notificationRepository.create("tickets_removed", msg, userId);
                    }
                }
            }
        } catch (Exception ignored) { }
    // Notify the user their organiser request was approved
    try {
        String clubName = clubRepository.getClubNameById(clubId);
        String message = (clubName == null || clubName.isBlank())
            ? "Your organiser request was approved."
            : "You have been approved as an organiser for '" + clubName + "'.";
        notificationRepository.create("organiser_approved", message, userId);
    } catch (Exception ignored) { }
    }

    /** Reject: delete pending row; if nothing deleted, fall back to 'member'. */
    @Transactional
    public void rejectOrganizer(Long userId, int clubId) {
        int deleted = userClubRepository.deletePending(userId, clubId);
        if (deleted == 0) {
            clubRepository.updateUserclubStatus(userId, clubId, "member");
        }
        // Create a notification to inform the user of rejection
        // Fetch club name for a clearer message (lightweight query)
        String clubName = null;
        try {
            clubName = clubRepository.findById(clubId) != null ? clubRepository.findById(clubId).getName() : null;
        } catch (Exception ignored) { }
        String message = clubName == null ?
                "Your organiser request was rejected." :
                "Your request to become organiser for '" + clubName + "' was rejected.";
        notificationRepository.create("organiser_rejected", message, userId);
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

    /** Notify the requester that their club is pending admin approval. */
    public void notifyClubSubmission(Long userId, int clubId) {
        String clubName = clubRepository.getClubNameById(clubId);
        String msg = (clubName == null || clubName.isBlank())
                ? "Your club submission is pending approval."
                : "Your club '" + clubName + "' is pending approval.";
        notificationRepository.create("club_pending", msg, userId);
    }

    /* ------------------------------------ Membership ------------------------------------ */

    /** Unenrol user from club. */
    public boolean unenrollClub(Long userId, int clubId) {
        if (userId == null) return false;
        // Prevent organisers from leaving their club to avoid orphaning organiser role
        if (clubRepository.isUserOrganizerOfClub(userId, clubId)) {
            return false; // block
        }
        return clubRepository.removeUserFromClub(userId, clubId);
    }

    /** Check if user is a member of a club. */
    public boolean isUserMemberOfClub(Long userId, int clubId) {
        return clubRepository.isUserMemberOfClub(userId, clubId);
    }

    /** Check if user is an organiser of a club. */
    public boolean isUserOrganizerOfClub(Long userId, int clubId) {
        return clubRepository.isUserOrganizerOfClub(userId, clubId);
    }

    /** Join club if not already a member. */
    public boolean joinClub(Long userId, int clubId) {
        if (clubRepository.isUserMemberOfClub(userId, clubId)) return false;
        clubRepository.addUserToClub(userId, clubId);
        return true;
    }

    /** Return total number of members for this club (all statuses). */
    @Transactional(readOnly = true)
    public int countMembers(int clubId) {
        try {
            return eventRepository.countMembersForClub(clubId);
        } catch (Exception e) {
            return 0;
        }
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

    /** Search clubs excluding any that the given user already joined or organizes. */
    public List<ClubModel> searchClubsExcludingUser(String q, String category, long userId) {
        return clubRepository.searchExcludingUser(q, category, userId);
    }

    /** For autocomplete UIs (you already return Map<String,Object> here). */
    public List<Map<String, Object>> suggestClubs(String q) {
        return clubRepository.suggestClubs(q);
    }

    public List<ClubModel> getClubsForUser(Long userId) {
        if (userId == null) return List.of();
        return clubRepository.findClubsForUser(userId);
    }

    /* ------------------------------------- Updates ------------------------------------- */

    /**
     * Update club details (name, description) if user is organiser.
     * @return true if updated, false otherwise
     */
    @Transactional
    public boolean updateClubDetails(Long userId, int clubId, String name, String description) {
        if (userId == null) return false;
        // Authorize: must be organiser of this club
        if (!clubRepository.isUserOrganizerOfClub(userId, clubId)) return false;

        // Basic validation/normalization
        String nm = name == null ? null : name.trim();
        if (nm == null || nm.isEmpty()) return false;
        String desc = description == null ? null : description.trim();
        int rows = clubRepository.updateClubDetails(clubId, nm, desc);
        return rows > 0;
    }

    /**
     * Delete a club (soft delete) if user is organiser.
     * @return true if deleted, false otherwise
     */
    @Transactional
    public boolean deleteClub(Long userId, int clubId) {
        if (userId == null) return false;
        if (!clubRepository.isUserOrganizerOfClub(userId, clubId)) return false;
        // Soft delete the club
        int changed = clubRepository.softDeleteClub(clubId);
        if (changed <= 0) return false;

        // Gather club name for nicer messages (best-effort)
    String clubName = clubRepository.getClubNameById(clubId);

        // Collect all users who were members/organisers BEFORE removing memberships
        java.util.List<Long> userIds = java.util.Collections.emptyList();
        try { userIds = clubRepository.listMemberIdsByClub(clubId); } catch (Exception ignored) { }

        // Remove all memberships
        try { clubRepository.deleteAllMembershipsForClub(clubId); } catch (Exception ignored) { }

    // Remove organiser badge for this club from all users (and the badge if unused)
    try { clubRepository.removeOrganizerBadgeForClub(clubId); } catch (Exception ignored) { }

        // Notify affected users
        if (userIds != null && !userIds.isEmpty()) {
            String msg = clubName == null
                ? "A club you were a member of was deleted and you were removed."
                : "The club '" + clubName + "' was deleted and you were removed from it.";
            for (Long uid : userIds) {
                if (uid != null) {
                    notificationRepository.create("club_deleted", msg, uid);
                }
            }
        }

        return true;
    }

    /* --------------------------------- Images --------------------------------- */
    /** Store club image bytes and metadata. */
    @Transactional
    public void setClubImage(int clubId, byte[] data, String contentType, String filename) {
        if (data == null || data.length == 0) return;
        clubRepository.setClubImage(clubId, data, contentType, filename);
    }

    /** Fetch club image for streaming. */
    @Transactional(readOnly = true)
    public au.edu.rmit.sept.webapp.club.repositories.ClubRepository.ClubImage fetchClubImage(int clubId) {
        return clubRepository.fetchClubImage(clubId);
    }

    /**
     * Checks if a user is already a member or organizer of a club.
     * @param userId The ID of the user.
     * @param clubId The ID of the club.
     * @return True if the user is already a member or organizer, false otherwise.
     */
    @Transactional(readOnly = true)
    public boolean isUserAlreadyOrganizerOrMember(Long userId, int clubId) {
        return userClubRepository.existsByIdUserIdAndIdClubId(userId, clubId);
    }

    /**
     * Adds a notification for a user who has requested to become an organizer for a new or existing club.
     * @param userId The ID of the user.
     * @param clubId The ID of the club.
     * @param isNewClub Indicates if the club is newly created.
     */
    @Transactional
    public void addNotificationForOrganizerRequest(Long userId, int clubId, boolean isNewClub) {
        String clubName = clubRepository.getClubNameById(clubId);
        String message;
        if (isNewClub) {
            message = (clubName == null || clubName.isBlank())
                ? "Your new club has been created and your request to become an organizer is pending approval."
                : "Your new club '" + clubName + "' has been created and your request to become an organizer is pending approval.";
        } else {
            message = (clubName == null || clubName.isBlank())
                ? "Your request to become an organizer is pending approval."
                : "Your request to become an organizer for '" + clubName + "' is pending approval.";
        }
        notificationRepository.create("organizer_request_pending", message, userId);
    }
}
