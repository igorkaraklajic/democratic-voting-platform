package at.ac.tuwien.sepr.groupphase.backend.repository;

import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<ApplicationUser, Long> {

    /**
     * Used to retrieve the user given the email.
     *
     * @param email used for search
     * @return the user with the corresponding email
     */
    Optional<ApplicationUser> findByEmailIgnoreCase(String email);

    /**
     * Checks whether an account exists for the given e-mail address.
     *
     * @param email the normalized or raw e-mail address
     * @return true if an account with this e-mail exists
     */
    boolean existsByEmailIgnoreCase(String email);
}
