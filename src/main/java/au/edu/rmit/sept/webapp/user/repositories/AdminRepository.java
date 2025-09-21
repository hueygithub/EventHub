package au.edu.rmit.sept.webapp.user.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import au.edu.rmit.sept.webapp.user.models.AdminModel;

import java.util.Optional;

/**
 * Repository interface for Admin entity operations.
 * Extends JpaRepository to provide CRUD and query methods for AdminModel.
 */
public interface AdminRepository extends JpaRepository<AdminModel, Long> {

    /**
     * Finds an admin by email address.
     * @param email Admin email
     * @return Optional containing AdminModel if found, or empty if not
     */
    Optional<AdminModel> findByEmail(String email);

    /**
     * Checks if an admin exists with the given email address.
     * @param email Admin email
     * @return true if exists, false otherwise
     */
    boolean existsByEmail(String email);
}