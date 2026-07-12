package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.entity.VerificationCode;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.service.EmailService;
import at.ac.tuwien.sepr.groupphase.backend.service.MailQueueService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class EmailServiceImpl implements EmailService {

    @Value("${spring.mail.properties.mail.smtp.from}")
    private String fromAddress;
    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);
    private static final String PREVIEW_FINGERPRINT = "preview-voter-fingerprint";
    private final JavaMailSender mailSender;
    private final MailQueueService mailQueueService;
    private final String frontendUrl;
    private final String appName;
    private final MessageSource messageSource;

    public EmailServiceImpl(JavaMailSender mailSender, MailQueueService mailQueueService,
                            @Value("${app.frontend-url}") String frontendUrl,
                            @Value("${app.name:Pnyx}") String appName, MessageSource messageSource) {
        this.mailSender = mailSender;
        this.mailQueueService = mailQueueService;
        this.frontendUrl = frontendUrl;
        this.appName = appName;
        this.messageSource = messageSource;
    }

    /**
     * Enqueues custom election mails for rate-limited, asynchronous delivery instead of sending them
     * directly. Each voter is marked INVITED on enqueue so the periodic resend job does not queue the
     * same invitation again before the mail has actually been dispatched.
     *
     * @param requests the mails to enqueue
     */
    @Override
    public void sendCustomEmails(List<CustomEmailRequest> requests) {
        for (CustomEmailRequest request : requests) {
            mailQueueService.enqueue(request.voter().getEmail(), request.subject(), buildCustomBody(request), appName);
            request.voter().setStatus(VoterStatus.INVITED);
        }
    }

    private String buildCustomBody(CustomEmailRequest request) {
        Locale locale = localeFor(request.creator());
        if (!request.hasTransferredVote()) {
            return buildElectionInvitationText(request.customBody(), request.creator(), request.voter().getVoterFingerprint(),
                request.transferredEmails(), locale);
        }
        return baseTextTransfer(request.transferredEmails().getFirst(), request.creator(), locale);
    }

    /**
     * Builds the final invitation text shown in the admin preview.
     *
     * @param customBody custom text entered by the election administrator
     * @return complete mail body with a non-functional preview fingerprint
     */
    public String buildElectionInvitationPreviewText(String customBody, ApplicationUser creator) {
        return buildElectionInvitationText(customBody, creator, PREVIEW_FINGERPRINT, List.of(), localeFor(creator));
    }

    private String buildElectionInvitationText(String customBody, ApplicationUser creator, String voterFingerprint,
                                               List<Voter> transferredEmails, Locale locale) {
        StringBuilder text = new StringBuilder();
        if (customBody != null && !customBody.isBlank()) {
            text.append(customBody.strip()).append("\n\n");
        }
        String baseInv = baseTextInvitation(voterFingerprint, creator, transferredEmails, locale);
        return text.append(baseInv).toString();
    }

    private String baseTextInvitation(String voterFingerprint, ApplicationUser creator, List<Voter> transferredEmails, Locale locale) {
        final String baseTextPre = msg("email.invitation.linkIntro", locale) + "\n";
        final String baseTextPost = "\n\n" + msg("email.invitation.doNotForward", locale) + " \n\n"
            + msg("email.bestRegards", locale) + "\n" + creator.getUserName() + "\n" + creator.getEmail();

        StringBuilder baseString = new StringBuilder(baseTextPre + frontendUrl + "/verify?fingerprint=" + voterFingerprint + "\n\n");
        if (transferredEmails != null && !transferredEmails.isEmpty()) {
            for (Voter voter : transferredEmails) {
                baseString.append(msg("email.invitation.transferredVote", locale, voter.getEmail()))
                    .append(" ")
                    .append(frontendUrl)
                    .append("/verify?fingerprint=")
                    .append(voter.getVoterFingerprint())
                    .append("\n\n");
            }
        }
        return baseString + baseTextPost;
    }


    private String baseTextTransfer(Voter transferedTo, ApplicationUser creator, Locale locale) {
        return msg("email.transfer.intro", locale, transferedTo.getEmail()) + "\n\n"
            + msg("email.transfer.ifIncorrect", locale) + "\n\n"
            + msg("email.transfer.doNotForward", locale) + "\n\n" + msg("email.bestRegards", locale) + "\n"
            + creator.getUserName() + "\n" + creator.getEmail();
    }

    @Override
    public void sendAccountConfirmationMail(String to, VerificationCode code) {
        log.trace("Sending confirmation mail to {}", to);
        // The recipient has no stored language preference yet at registration time, so the
        // account confirmation mail is rendered in the default (English) locale.
        Locale locale = Locale.ENGLISH;
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(fromAddress);
        message.setTo(to);
        message.setSubject(msg("email.confirmation.subject", locale));
        message.setText(msg("email.confirmation.intro", locale, appName)
            + "\n\n" + msg("email.confirmation.codeLabel", locale) + " " + code.getCode()
            + "\n" + msg("email.confirmation.enterHere", locale) + " " + frontendUrl + "/code"
            + "\n\n" + msg("email.bestRegards", locale) + "\n" + msg("email.confirmation.team", locale, appName));
        mailSender.send(message);
    }

    private String msg(String key, Locale locale, Object... args) {
        return messageSource.getMessage(key, args, locale);
    }

    /**
     * Resolves the mail locale from a user's stored language preference ("en", "de", "zh"),
     * defaulting to English when unknown or absent.
     */
    private static Locale localeFor(ApplicationUser user) {
        String lang = user == null ? null : user.getLanguage();
        if (lang == null) {
            return Locale.ENGLISH;
        }
        String normalized = lang.toLowerCase();
        if (normalized.startsWith("de")) {
            return Locale.GERMAN;
        }
        if (normalized.startsWith("zh") || normalized.startsWith("ch")) {
            return Locale.CHINESE;
        }
        return Locale.ENGLISH;
    }
}
