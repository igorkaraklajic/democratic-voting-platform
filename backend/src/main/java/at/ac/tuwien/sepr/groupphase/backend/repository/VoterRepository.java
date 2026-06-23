package at.ac.tuwien.sepr.groupphase.backend.repository;

import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.Set;

public interface VoterRepository extends JpaRepository<Voter, Long> {
    Optional<Voter> findByVoterFingerprint(String voterFingerprint);

    Optional<Voter> findByVotingToken(String votingToken);

    @Query("SELECT voter.email FROM Voter voter WHERE voter.election.id = :electionId")
    Set<String> findEmailsByElectionId(@Param("electionId") Long electionId);

    @Query("SELECT v FROM Voter v WHERE v.email = :email AND v.election.id = :electionId")
    Optional<Voter> findByEmailAndElectionId(@Param("email") String email, @Param("electionId") Long electionId);
}



