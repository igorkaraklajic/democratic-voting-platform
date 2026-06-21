package at.ac.tuwien.sepr.groupphase.backend.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.validation.constraints.NotNull;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.util.List;

@Entity
public class EncryptedBallotEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "election_id", nullable = false)
    @JsonBackReference
    private Election election;

    /**
     * This is the tracking code of the ballot.
     * Do not confuse it with votingToken of entity Voter.
     */
    @Column(nullable = false, unique = true)
    private String voterToken;

    @OneToMany(mappedBy = "ballot", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference
    private List<EncryptedVoteEntity> votes;

    public EncryptedBallotEntity(List<EncryptedVoteEntity> votes, String voterToken, Election election) {
        this.votes = votes;
        this.voterToken = voterToken;
        this.election = election;
    }

    public EncryptedBallotEntity() {
    }

    public Long getId() {
        return id;
    }

    public Election getElection() {
        return election;
    }

    public void setElection(Election election) {
        this.election = election;
    }

    public String getVoterToken() {
        return voterToken;
    }

    public void setVoterToken(String voterToken) {
        this.voterToken = voterToken;
    }

    public List<EncryptedVoteEntity> getVotes() {
        return votes;
    }

    public void setVotes(List<EncryptedVoteEntity> votes) {
        this.votes = votes;
    }
}