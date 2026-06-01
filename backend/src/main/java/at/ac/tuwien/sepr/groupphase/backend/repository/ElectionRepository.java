package at.ac.tuwien.sepr.groupphase.backend.repository;

import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ElectionRepository extends JpaRepository<Election, Long> {

    @Query("SELECT e FROM Election e WHERE e.status = 'SCHEDULED' AND e.startAt <= CURRENT TIMESTAMP ")
    List<Election> getElectionsToStart();

    @Query("SELECT e FROM Election e WHERE e.status = 'ACTIVE' AND e.endAt <= CURRENT TIMESTAMP ")
    List<Election> getElectionsToStop();

    @Query("SELECT e FROM Election e WHERE e.status = 'ACTIVE' "
        + "AND EXISTS (SELECT v FROM Voter v WHERE v.election = e AND v.status = 'PENDING')")
    List<Election> getActiveElectionsWithPendingVoters();

    // Spring matches "CreatorId" to our private Long creatorId field
    List<Election> findByCreatorId(Long creatorId);


}
