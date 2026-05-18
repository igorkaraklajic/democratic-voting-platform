package at.ac.tuwien.sepr.groupphase.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "Voter")
public class Voter {
    //rows

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY) // Lädt die Election NICHT aus der DB
    @JoinColumn(name = "election")
    @JsonIgnore // Versteckt das Objekt im JSON
    private Election election;

    @Email
    @NotNull
    private String email;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VoterStatus status;

    @NotNull
    @Column(nullable = false)
    private String voterFingerprint;

    //constructors
    public Voter() {
    }

    public Voter(Long id, String email, VoterStatus status, String voterFingerprint) {
        this.id = id;
        //this.electionId = electionId;
        this.email = email;
        this.status = status;
        this.voterFingerprint = voterFingerprint;
    }

    //getters and setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
    /*
    public Long getElectionId() {
        return electionId;
    }

    public void setElectionId(Long electionId) {
        this.electionId = electionId;
    }

     */

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public VoterStatus getStatus() {
        return status;
    }

    public void setStatus(VoterStatus status) {
        this.status = status;
    }

    public String getVoterFingerprint() {
        return voterFingerprint;
    }

    public void setVoterFingerprint(String voterFingerprint) {
        this.voterFingerprint = voterFingerprint;
    }

    public void setElection(Election election) {
        this.election = election;
    }

    public Election getElection() {
        return election;
    }
}
