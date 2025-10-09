// src/main/java/au/edu/rmit/sept/webapp/user/repositories/UserClubRepository.java
package au.edu.rmit.sept.webapp.user.repositories;

import au.edu.rmit.sept.webapp.club.models.PendingOrganizerRequest;
import au.edu.rmit.sept.webapp.user.models.UserClubModel;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface UserClubRepository extends JpaRepository<UserClubModel, UserClubModel.UserClubId> {

    boolean existsByIdUserIdAndStatus(Long userId, String status);

    /**
     * Checks if a user is already a member or organizer of a specific club.
     * @param userId The ID of the user.
     * @param clubId The ID of the club.
     * @return True if the user is already a member or organizer, false otherwise.
     */
    boolean existsByIdUserIdAndIdClubId(Long userId, int clubId);

    @Query(value = """
        SELECT u.UserID   AS userId,
               u.Name     AS userName,
               c.ClubID   AS clubId,
               c.Name     AS clubName
        FROM userclub uc
        JOIN users u ON u.UserID = uc.UserID
        JOIN club  c ON c.ClubID = uc.ClubID
        WHERE uc.Status = 'pendingorganiser'
        ORDER BY c.Name, u.Name
        """, nativeQuery = true)
    List<Object[]> findPendingOrganizerRows();

    @Transactional
    @Modifying
    @Query("UPDATE UserClubModel uc " +
           "SET uc.status = :status " +
           "WHERE uc.id.userId = :userId AND uc.id.clubId = :clubId")
       int updateStatus(@Param("userId") Long userId,
                                    @Param("clubId") Integer clubId,
                     @Param("status") String status);

    @Transactional
    @Modifying
    @Query("DELETE FROM UserClubModel uc " +
           "WHERE uc.id.userId = :userId AND uc.id.clubId = :clubId AND uc.status = 'pendingorganiser'")
       int deletePending(@Param("userId") Long userId,
                                     @Param("clubId") Integer clubId);
}
