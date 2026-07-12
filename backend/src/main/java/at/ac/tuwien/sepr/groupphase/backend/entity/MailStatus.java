package at.ac.tuwien.sepr.groupphase.backend.entity;

/**
 * Lifecycle status of a queued outgoing mail.
 */
public enum MailStatus {
    /** Waiting to be picked up by the dispatcher. */
    PENDING,
    /** Claimed by a dispatcher run and currently being handed to the mail server. */
    SENDING,
    /** Successfully handed to the mail server. */
    SENT,
    /** Permanently failed after exhausting the configured number of attempts. */
    FAILED
}
