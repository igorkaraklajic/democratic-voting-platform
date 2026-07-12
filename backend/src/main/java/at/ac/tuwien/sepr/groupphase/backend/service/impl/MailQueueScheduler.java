package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.service.MailQueueService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically drains the mail queue. The fixed delay (not fixed rate) guarantees that runs never
 * overlap on this instance; cross-instance overlap is handled by the row locking in
 * {@link MailQueueService#dispatchDueMails()}.
 */
@Component
public class MailQueueScheduler {

    private static final Logger log = LoggerFactory.getLogger(MailQueueScheduler.class);

    private final MailQueueService mailQueueService;

    public MailQueueScheduler(MailQueueService mailQueueService) {
        this.mailQueueService = mailQueueService;
    }

    @Scheduled(fixedDelayString = "${mail.queue.poll-interval-ms:5000}", initialDelay = 0)
    public void dispatch() {
        log.trace("dispatch()");
        try {
            mailQueueService.dispatchDueMails();
        } catch (Exception e) {
            log.error("Mail queue dispatch run failed", e);
        }
    }
}
