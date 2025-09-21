
/**
 * Repository interface for UserClub entity operations.
 * Extends JpaRepository to provide CRUD and query methods for UserClubModel.
 */
package au.edu.rmit.sept.webapp.user.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import au.edu.rmit.sept.webapp.user.models.UserClubModel;

/**
 * Repository interface for UserClub entity operations.
 */
public interface UserClubRepository extends JpaRepository<UserClubModel, UserClubModel.UserClubId> {
    /**
     * Checks if a user has a club membership with a specific status.
     * @param userId User ID
     * @param status Membership status
     * @return true if exists, false otherwise
     */
    boolean existsByIdUserIdAndStatus(Long userId, String status);
}