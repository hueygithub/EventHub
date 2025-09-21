package au.edu.rmit.sept.webapp.club.services;

import au.edu.rmit.sept.webapp.club.models.ClubModel;
import au.edu.rmit.sept.webapp.club.repositories.ClubRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ClubService {
    private final ClubRepository clubRepository;

    public ClubService(ClubRepository clubRepository) {
        this.clubRepository = clubRepository;
    }

    public boolean unenrollClub(Long userId, int clubId) {
        if (userId == null) return false;
        return clubRepository.removeUserFromClub(userId, clubId);
    }

    public List<ClubModel> getAllClubs() {
        return clubRepository.findAll();
    }

    public ClubModel getClubById(int id) {
        return clubRepository.findById(id);
    }

    public List<ClubModel> searchClubs(String q, String category) {
        return clubRepository.search(q, category);
    }

    public List<Map<String, Object>> suggestClubs(String q) {
        return clubRepository.suggestClubs(q);
    }

    public List<ClubModel> getClubsForUser(Long userId) {
        if (userId == null) return List.of();
        return clubRepository.findClubsForUser(userId);
    }

    public boolean isUserMemberOfClub(Long userId, int clubId) {
        return clubRepository.isUserMemberOfClub(userId, clubId);
    }

    public boolean joinClub(Long userId, int clubId) {
        if (clubRepository.isUserMemberOfClub(userId, clubId)) {
            return false;
        }
        clubRepository.addUserToClub(userId, clubId);
        return true;
    }

    public boolean isUserOrganizerOfClub(Long userId, int clubId) {
        if (userId == null) return false;
        return clubRepository.isUserOrganizerOfClub(userId, clubId);
    }
}