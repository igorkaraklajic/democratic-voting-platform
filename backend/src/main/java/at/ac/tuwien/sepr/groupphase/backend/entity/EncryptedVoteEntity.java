package at.ac.tuwien.sepr.groupphase.backend.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

@Entity
public class EncryptedVoteEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ballot_id", nullable = false)
    @JsonBackReference
    private EncryptedBallotEntity ballot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "option_id", nullable = false)
    private Option option;

    @NotEmpty
    @Column(nullable = false, columnDefinition = "TEXT")
    private String ciphertextX;

    @NotEmpty
    @Column(nullable = false, columnDefinition = "TEXT")
    private String ciphertextY;

    public EncryptedVoteEntity(EncryptedBallotEntity ballot, Option option, String ciphertextX, String ciphertextY) {
        this.ballot = ballot;
        this.option = option;
        this.ciphertextX = ciphertextX;
        this.ciphertextY = ciphertextY;
    }

    public EncryptedVoteEntity() {
    }

    public Long getId() {
        return id;
    }


    public EncryptedBallotEntity getBallot() {
        return ballot;
    }

    public void setBallot(EncryptedBallotEntity ballot) {
        this.ballot = ballot;
    }

    public Option getOption() {
        return option;
    }

    public void setOption(Option option) {
        this.option = option;
    }

    public String getCiphertextX() {
        return ciphertextX;
    }

    public void setCiphertextX(String ciphertextX) {
        this.ciphertextX = ciphertextX;
    }

    public String getCiphertextY() {
        return ciphertextY;
    }

    public void setCiphertextY(String ciphertextY) {
        this.ciphertextY = ciphertextY;
    }
}
