
/**
 * Repository interface for User entity operations.
 * Extends JpaRepository to provide CRUD and query methods for UserModel.
 */
package au.edu.rmit.sept.webapp.user.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update UserModel u set u.name = :name where u.userId = :userId")
    int updateDisplayName(@Param("userId") long userId, @Param("name") String name);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update UserModel u set u.imageURL = :imageUrl where u.userId = :userId")
    int updateImageUrl(@Param("userId") long userId, @Param("imageUrl") String imageUrl);

}
