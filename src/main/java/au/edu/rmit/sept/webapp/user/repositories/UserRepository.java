
/**
 * Repository interface for User entity operations.
 * Extends JpaRepository to provide CRUD and query methods for UserModel.
 */
package au.edu.rmit.sept.webapp.user.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import au.edu.rmit.sept.webapp.user.models.UserModel;

import java.util.Optional;

/**
 * Repository interface for User entity operations.
 */
public interface UserRepository extends JpaRepository<UserModel, Long> {
    /**
     * Finds a user by email address.
     * @param email User email
     * @return Optional containing UserModel if found
     */
    Optional<UserModel> findByEmail(String email);

    /**
     * Checks if a user exists by email address.
     * @param email User email
     * @return true if exists, false otherwise
     */
    boolean existsByEmail(String email);
}
