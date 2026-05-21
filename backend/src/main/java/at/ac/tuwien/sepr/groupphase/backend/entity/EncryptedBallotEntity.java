package at.ac.tuwien.sepr.groupphase.backend.entity;

import at.ac.tuwien.sepr.groupphase.backend.convertor.EncryptedBallotConvertor;
import electionguard.ballot.EncryptedBallot;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Convert;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.validation.constraints.NotNull;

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
    private Long electionId;

    //constructors
    public EncryptedBallotEntity() {
    }

    public EncryptedBallotEntity(EncryptedBallot encryptedBallot, Long electionId) {
        this.encryptedBallot = encryptedBallot;
        this.electionId = electionId;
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

    public Long getElectionId() {
        return electionId;
    }

    public void setElectionId(Long electionId) {
        this.electionId = electionId;
    }
}
