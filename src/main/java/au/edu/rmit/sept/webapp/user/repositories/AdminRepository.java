package au.edu.rmit.sept.webapp.user.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import au.edu.rmit.sept.webapp.user.models.AdminModel;

import java.util.Optional;

/**
 * Repository interface for Admin entity operations.
 * Extends JpaRepository to provide CRUD and query methods for AdminModel.
 */
public interface AdminRepository extends JpaRepository<AdminModel, Long> {
    Optional<AdminModel> findByEmail(String email);
    boolean existsByEmail(String email);
}