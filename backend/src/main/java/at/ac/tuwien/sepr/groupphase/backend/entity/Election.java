package at.ac.tuwien.sepr.groupphase.backend.entity;

import at.ac.tuwien.sepr.groupphase.backend.ElectionContainer;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import electionguard.tally.AccumulateTally;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "elections")
public class Election {

    //rows

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotNull
    private Long creatorId;
    @NotNull
    private String title;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Enumerated(EnumType.STRING)
    private ElectionStatus status;
    private OffsetDateTime startAt;
    private OffsetDateTime endAt;
    @NotEmpty
    @OneToMany(mappedBy = "election", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private List<Question> questions;
    @NotEmpty
    @OneToMany(mappedBy = "election", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private List<Voter> voters;
    @Column(columnDefinition = "TEXT")
    private String customMail;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "json")
    private ElectionContainer container;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "json")
    private AccumulateTally tally;

    //constructors
    public Election() {
    }

    public Election(Long id, Long creatorId, String title,
                    String description, ElectionStatus status, OffsetDateTime startAt,
                    OffsetDateTime endAt, List<Question> questions, List<Voter> voters, ElectionContainer container,
                    AccumulateTally tally, String customMail) {
        this.id = id;
        this.creatorId = creatorId;
        this.title = title;
        this.description = description;
        this.status = status;
        this.startAt = startAt;
        this.endAt = endAt;
        this.questions = questions != null ? questions : new ArrayList<>();
        this.voters = voters != null ? voters : new ArrayList<>();
        this.container = container;
        this.tally = tally;
        this.customMail = customMail;
    }

    //getters and setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCreatorId() {
        return creatorId;
    }

    public void setCreatorId(Long creatorId) {
        this.creatorId = creatorId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ElectionStatus getStatus() {
        return status;
    }

    public void setStatus(ElectionStatus status) {
        this.status = status;
    }

    public OffsetDateTime getStartAt() {
        return startAt;
    }

    public void setStartAt(OffsetDateTime startAt) {
        this.startAt = startAt;
    }

    public OffsetDateTime getEndAt() {
        return endAt;
    }

    public void setEndAt(OffsetDateTime endAt) {
        this.endAt = endAt;
    }

    public List<Question> getQuestions() {
        return questions;
    }

    public void setQuestions(List<Question> questions) {
        this.questions = questions;
    }

    public List<Voter> getVoters() {
        return voters;
    }

    public void setVoters(List<Voter> voters) {
        this.voters = voters;
    }

    public String getCustomMail() {
        return customMail;
    }

    public void setCustomMail(String customMail) {
        this.customMail = customMail;
    }

    public ElectionContainer getContainer() {
        return container;
    }

    public void setContainer(ElectionContainer container) {
        this.container = container;
    }

    public AccumulateTally getTally() {
        return tally;
    }

    public void setTally(AccumulateTally tally) {
        this.tally = tally;
    }
}