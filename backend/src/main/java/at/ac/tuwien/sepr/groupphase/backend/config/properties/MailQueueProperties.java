package at.ac.tuwien.sepr.groupphase.backend.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration for the database-backed mail queue.
 * Bound from the {@code mail.queue.*} keys in {@code application.yml}, which in turn read the
 * {@code MAIL_QUEUE_*} environment variables (with sensible defaults if they are absent).
 */
@Component
@ConfigurationProperties(prefix = "mail.queue")
public class MailQueueProperties {

    /** Maximum number of mails handed to the mail server per rolling minute. */
    private int ratePerMinute = 100;

    /** Maximum number of delivery attempts before a mail is marked FAILED. */
    private int maxAttempts = 3;

    /** How often the dispatcher polls the queue, in milliseconds. */
    private long pollIntervalMs = 5000;


    public int getRatePerMinute() {
        return ratePerMinute;
    }

    public void setRatePerMinute(int ratePerMinute) {
        this.ratePerMinute = ratePerMinute;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public void setMaxAttempts(int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    public long getPollIntervalMs() {
        return pollIntervalMs;
    }

    public void setPollIntervalMs(long pollIntervalMs) {
        this.pollIntervalMs = pollIntervalMs;
    }
}
