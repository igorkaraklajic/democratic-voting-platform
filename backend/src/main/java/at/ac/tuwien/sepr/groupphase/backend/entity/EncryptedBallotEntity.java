package at.ac.tuwien.sepr.groupphase.backend.entity;

import at.ac.tuwien.sepr.groupphase.backend.convertor.EncryptedBallotConvertor;
import com.fasterxml.jackson.annotation.JsonBackReference;
import electionguard.ballot.EncryptedBallot;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Convert;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.validation.constraints.NotNull;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class EncryptedBallotEntity {

    //rows
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotNull
    @Convert(converter = EncryptedBallotConvertor.class)
    @Column(columnDefinition = "TEXT")
    private EncryptedBallot encryptedBallot;
    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "election_id", nullable = false)
    @JsonBackReference
    private Election election;

    //constructors
    public EncryptedBallotEntity() {
    }

    public EncryptedBallotEntity(EncryptedBallot encryptedBallot, Election election) {
        this.encryptedBallot = encryptedBallot;
        this.election = election;
    }

    //getters and setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public EncryptedBallot getEncryptedBallot() {
        return encryptedBallot;
    }

    public void setEncryptedBallot(EncryptedBallot encryptedBallot) {
        this.encryptedBallot = encryptedBallot;
    }

    public Election getElection() {
        return election;
    }

    public void setElection(Election election) {
        this.election = election;
    }
}
