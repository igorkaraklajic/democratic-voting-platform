package at.ac.tuwien.sepr.groupphase.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

/**
 * A single outgoing mail buffered in the database instead of being sent directly.
 * The {@link at.ac.tuwien.sepr.groupphase.backend.service.MailQueueService} dispatcher
 * picks entries up in rate-limited batches and delivers them.
 */
@Entity
@Table(name = "mail_queue", indexes = {
    @Index(name = "idx_mail_queue_status_created", columnList = "status, createdAt"),
    @Index(name = "idx_mail_queue_sent_at", columnList = "sentAt")
})
public class MailQueueEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    private String recipient;

    private String subject;

    @Lob
    @Column(length = 100_000)
    private String body;

    /**
     * Display name used as the mail's {@code From}.
     */
    private String fromName;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MailStatus status = MailStatus.PENDING;

    /**
     * Number of delivery attempts made so far.
     */
    @NotNull
    @Column(nullable = false)
    private int attempts = 0;

    @NotNull
    @Column(nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    /**
     * When the mail was successfully handed to the mail server; {@code null} until then.
     */
    private OffsetDateTime sentAt;

    /**
     * Last error message in case of a failed attempt.
     */
    @Column(length = 2000)
    private String errorMessage;

    public MailQueueEntry() {
    }

    public MailQueueEntry(String recipient, String subject, String body, String fromName) {
        this.recipient = recipient;
        this.subject = subject;
        this.body = body;
        this.fromName = fromName;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRecipient() {
        return recipient;
    }

    public void setRecipient(String recipient) {
        this.recipient = recipient;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getFromName() {
        return fromName;
    }

    public void setFromName(String fromName) {
        this.fromName = fromName;
    }

    public MailStatus getStatus() {
        return status;
    }

    public void setStatus(MailStatus status) {
        this.status = status;
    }

    public int getAttempts() {
        return attempts;
    }

    public void setAttempts(int attempts) {
        this.attempts = attempts;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public OffsetDateTime getSentAt() {
        return sentAt;
    }

    public void setSentAt(OffsetDateTime sentAt) {
        this.sentAt = sentAt;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
