package at.ac.tuwien.sepr.groupphase.backend.repository;

import at.ac.tuwien.sepr.groupphase.backend.entity.EncryptedBallotEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EncryptedBallotEntityRepository extends JpaRepository<EncryptedBallotEntity, Long> {
    List<EncryptedBallotEntity> findByElection_Id(Long electionId);
}
