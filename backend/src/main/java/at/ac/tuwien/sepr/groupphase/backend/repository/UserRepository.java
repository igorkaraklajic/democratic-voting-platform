package at.ac.tuwien.sepr.groupphase.backend.repository;

import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<ApplicationUser, Long> {

    /**
     * Used to retrieve the user given the email.
     *
     * @param email used for search
     * @return the user with the corresponding email
     */
    ApplicationUser findUserByEmail(String email);
}
