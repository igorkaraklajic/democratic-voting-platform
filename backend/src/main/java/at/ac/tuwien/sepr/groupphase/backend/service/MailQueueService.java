package at.ac.tuwien.sepr.groupphase.backend.service;

/**
 * Database-backed queue for outgoing mails. Callers enqueue mails instead of sending them directly;
 * a scheduled dispatcher delivers them in rate-limited batches with retry handling.
 */
public interface MailQueueService {

    /**
     * Persists a mail in {@code PENDING} state for later, rate-limited delivery.
     *
     * @param recipient recipient address
     * @param subject   mail subject
     * @param body      mail body (plain text)
     * @param fromName  display name used as the {@code From} of the mail
     */
    void enqueue(String recipient, String subject, String body, String fromName);

    /**
     * Claims and delivers the next batch of due mails without exceeding the configured rolling-minute
     * rate limit. Intended to be invoked periodically by the scheduler. Failed mails are retried until
     * the configured maximum number of attempts is reached, after which they are marked {@code FAILED}.
     *
     * @return the number of mails successfully handed to the mail server in this run
     */
    int dispatchDueMails();
}
