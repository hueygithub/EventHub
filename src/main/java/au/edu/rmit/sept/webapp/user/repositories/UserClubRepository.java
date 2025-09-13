package au.edu.rmit.sept.webapp.user.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import au.edu.rmit.sept.webapp.user.models.UserClubModel;

public interface UserClubRepository extends JpaRepository<UserClubModel, UserClubModel.UserClubId> {
    boolean existsByIdUserIdAndStatus(Long userId, String status);
}