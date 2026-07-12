package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.config.properties.MailQueueProperties;
import at.ac.tuwien.sepr.groupphase.backend.entity.MailQueueEntry;
import at.ac.tuwien.sepr.groupphase.backend.entity.MailStatus;
import at.ac.tuwien.sepr.groupphase.backend.repository.MailQueueRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.MailQueueService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class MailQueueServiceImpl implements MailQueueService {

    private static final Logger log = LoggerFactory.getLogger(MailQueueServiceImpl.class);

    @Value("${spring.mail.properties.mail.smtp.from}")
    private String fromAddress;
    private final MailQueueRepository mailQueueRepository;
    private final JavaMailSender mailSender;
    private final MailQueueProperties properties;

    public MailQueueServiceImpl(MailQueueRepository mailQueueRepository, JavaMailSender mailSender,
                                MailQueueProperties properties) {
        this.mailQueueRepository = mailQueueRepository;
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void enqueue(String recipient, String subject, String body, String fromName) {
        log.trace("enqueue(recipient={}, subject={})", recipient, subject);
        mailQueueRepository.save(new MailQueueEntry(recipient, subject, body, fromName));
    }

    /**
     * Claims and delivers the next due batch in a single transaction. The claim query takes a write
     * lock on the selected rows and the entries are flipped to {@link MailStatus#SENDING} before any
     * mail leaves, so a concurrent run (or a second instance) cannot pick up the same entry. If the
     * run crashes, the transaction rolls back and the entries revert to {@code PENDING}. Per-mail
     * failures are caught individually so one bad recipient does not block the rest of the batch.
     */
    @Override
    @Transactional
    public int dispatchDueMails() {
        int budget = remainingRateBudget();
        if (budget <= 0) {
            log.debug("Mail rate limit reached for the current minute, skipping dispatch");
            return 0;
        }

        List<MailQueueEntry> batch = mailQueueRepository.findClaimableMails(MailStatus.PENDING, PageRequest.of(0, budget));
        if (batch.isEmpty()) {
            return 0;
        }

        // Reserve the claimed rows before sending so no parallel run can grab them again.
        for (MailQueueEntry entry : batch) {
            entry.setStatus(MailStatus.SENDING);
        }
        mailQueueRepository.saveAllAndFlush(batch);

        int sent = 0;
        for (MailQueueEntry entry : batch) {
            if (deliver(entry)) {
                sent++;
            }
        }
        mailQueueRepository.saveAll(batch);
        log.info("Mail dispatch run delivered {}/{} claimed mails", sent, batch.size());
        return sent;
    }

    private boolean deliver(MailQueueEntry entry) {
        entry.setAttempts(entry.getAttempts() + 1);
        try {
            mailSender.send(toMessage(entry));
            entry.setStatus(MailStatus.SENT);
            entry.setSentAt(OffsetDateTime.now());
            entry.setErrorMessage(null);
            return true;
        } catch (Exception e) {
            String reason = e.getMessage();
            entry.setErrorMessage(reason);
            if (entry.getAttempts() >= properties.getMaxAttempts()) {
                entry.setStatus(MailStatus.FAILED);
                log.error("Giving up on mail id={} to {} after {} attempts: {}",
                    entry.getId(), entry.getRecipient(), entry.getAttempts(), reason, e);
            } else {
                entry.setStatus(MailStatus.PENDING);
                log.warn("Mail id={} to {} failed on attempt {}/{}, will retry: {}",
                    entry.getId(), entry.getRecipient(), entry.getAttempts(), properties.getMaxAttempts(), reason);
            }
            return false;
        }
    }

    private SimpleMailMessage toMessage(MailQueueEntry entry) {
        SimpleMailMessage message = new SimpleMailMessage();
        /*
        In order to set the From email AND the From name,
        we need to switch to a different obj than SimpleMailMessage. until then, it's a comment here.

        if (entry.getFromName() != null) {
            message.setFrom(entry.getFromName());
        }
         */
        message.setFrom(fromAddress);
        message.setTo(entry.getRecipient());
        message.setSubject(entry.getSubject());
        message.setText(entry.getBody());
        return message;
    }

    /**
     * Remaining number of mails allowed in the current rolling minute.
     */
    private int remainingRateBudget() {
        OffsetDateTime windowStart = OffsetDateTime.now().minusMinutes(1);
        long sentInWindow = mailQueueRepository.countBySentAtAfter(windowStart);
        return properties.getRatePerMinute() - (int) sentInWindow;
    }
}
