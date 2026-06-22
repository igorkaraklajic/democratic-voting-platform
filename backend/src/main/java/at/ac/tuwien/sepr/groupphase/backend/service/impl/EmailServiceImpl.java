package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.entity.VerificationCode;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);
    private static final String PREVIEW_FINGERPRINT = "preview-voter-fingerprint";
    // Number of mails handed to the mail server per JavaMailSender.send() call.
    private static final int MAIL_BATCH_SIZE = 50;
    private final JavaMailSender mailSender;
    private final String frontendUrl;
    private final MessageSource messageSource;

    public EmailServiceImpl(JavaMailSender mailSender, @Value("${app.frontend-url}") String frontendUrl, MessageSource messageSource) {
        this.mailSender = mailSender;
        this.frontendUrl = frontendUrl;
        this.messageSource = messageSource;
    }

    /**
     * Sends custom election mails in batches, reusing a single mail-server connection per batch.
     *
     * @param requests the mails to send
     */
    @Override
    public void sendCustomEmails(List<CustomEmailRequest> requests) {
        for (int from = 0; from < requests.size(); from += MAIL_BATCH_SIZE) {
            int to = Math.min(from + MAIL_BATCH_SIZE, requests.size());
            sendBatch(requests.subList(from, to));
        }
    }


    private void sendBatch(List<CustomEmailRequest> batch) {
        Map<SimpleMailMessage, Voter> voterByMessage = new LinkedHashMap<>();
        for (CustomEmailRequest request : batch) {
            voterByMessage.put(buildCustomEmail(request), request.voter());
        }
        SimpleMailMessage[] messages = voterByMessage.keySet().toArray(new SimpleMailMessage[0]);

        mailSender.send(messages);
        for (Voter voter : voterByMessage.values()) {
            voter.setStatus(VoterStatus.INVITED);
        }
    }

    private SimpleMailMessage buildCustomEmail(CustomEmailRequest request) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("VoteFlow");
        message.setTo(request.voter().getEmail());
        message.setSubject(request.subject());
        Locale locale = localeFor(request.creator());
        if (!request.hasTransferredVote()) {
            message.setText(buildElectionInvitationText(request.customBody(), request.creator(), request.voter().getVoterFingerprint(),
                request.transferredEmails(), locale));
        } else {
            message.setText(baseTextTransfer(request.transferredEmails().getFirst(), request.creator(), locale));
        }
        return message;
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

        message.setFrom("VoteFlow");
        message.setTo(to);
        message.setSubject(msg("email.confirmation.subject", locale));
        message.setText(msg("email.confirmation.intro", locale)
            + "\n\n" + msg("email.confirmation.codeLabel", locale) + " " + code.getCode()
            + "\n" + msg("email.confirmation.enterHere", locale) + " " + frontendUrl + "/code"
            + "\n\n" + msg("email.bestRegards", locale) + "\n" + msg("email.confirmation.team", locale));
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
