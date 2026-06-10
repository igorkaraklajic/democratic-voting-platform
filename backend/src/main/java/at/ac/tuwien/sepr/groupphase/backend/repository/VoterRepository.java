package at.ac.tuwien.sepr.groupphase.backend.repository;

import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.Set;

public interface VoterRepository extends JpaRepository<Voter, Long> {
    Optional<Voter> findByVoterFingerprint(String voterFingerprint);

    Optional<Voter> findByVotingToken(String votingToken);

    Optional<Voter> findVoterByEmail(String email);

    @Query("SELECT voter.email FROM Voter voter WHERE voter.election.id = :electionId")
    Set<String> findEmailsByElectionId(Long electionId);
}
