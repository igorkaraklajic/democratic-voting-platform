package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.entity.VerificationCode;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);
    private static final String PREVIEW_FINGERPRINT = "preview-voter-fingerprint";
    // Number of mails handed to the mail server per JavaMailSender.send() call.
    private static final int MAIL_BATCH_SIZE = 50;
    private final JavaMailSender mailSender;
    private final String frontendUrl;

    public EmailServiceImpl(JavaMailSender mailSender, @Value("${app.frontend-url}") String frontendUrl) {
        this.mailSender = mailSender;
        this.frontendUrl = frontendUrl;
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
        if (!request.hasTransferredVote()) {
            message.setText(buildElectionInvitationText(request.customBody(), request.creator(), request.voter().getVoterFingerprint(),
                request.transferredEmails()));
        } else {
            message.setText(baseTextTransfer(request.transferredEmails().getFirst(), request.creator()));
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
        return buildElectionInvitationText(customBody, creator, PREVIEW_FINGERPRINT, List.of());
    }

    private String buildElectionInvitationText(String customBody, ApplicationUser creator, String voterFingerprint, List<Voter> transferredEmails) {
        StringBuilder text = new StringBuilder();
        if (customBody != null && !customBody.isBlank()) {
            text.append(customBody.strip()).append("\n\n");
        }
        String baseInv = baseTextInvitation(voterFingerprint, creator, transferredEmails);
        return text.append(baseInv).toString();
    }

    private String baseTextInvitation(String voterFingerprint, ApplicationUser creator, List<Voter> transferredEmails) {
        final String baseTextPre = "Click on this Link to Vote:\n";
        final String baseTextPost = "\n\nDo not forward this email to others. \n\nBest regards,\n" + creator.getUserName()
            + "\n" + creator.getEmail();

        StringBuilder baseString = new StringBuilder(baseTextPre + frontendUrl + "/verify?fingerprint=" + voterFingerprint + "\n\n");
        if (transferredEmails != null && !transferredEmails.isEmpty()) {
            for (Voter voter : transferredEmails) {
                baseString.append(voter.getEmail())
                    .append(" has transferred their vote to you. Please vote here on their behalf: ")
                    .append(frontendUrl)
                    .append("/verify?fingerprint=")
                    .append(voter.getVoterFingerprint())
                    .append("\n\n");
            }
        }
        return baseString + baseTextPost;
    }


    private String baseTextTransfer(Voter transferedTo, ApplicationUser creator) {
        return "Your vote has been transferred to " + transferedTo.getEmail() + ".\n\n"
            + "If this transfer is incorrect, please contact the election administrator listed below.\n\n"
            + "Do not forward this email.\n\nBest regards,\n"
            + creator.getUserName() + "\n" + creator.getEmail();
    }

    @Override
    public void sendAccountConfirmationMail(String to, VerificationCode code) {
        log.trace("Sending confirmation mail to {}", to);
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom("VoteFlow");
        message.setTo(to);
        message.setSubject("Confirmation mail");
        message.setText("Hello!\nThanks for joining VoteFlow! To verify your account and start creating an election, "
            + "please use the confirmation code below:\n\n"
            + "Confirmation Code: " + code.getCode()
            + "\nYou may enter the code here: " + frontendUrl + "/code"
            + "\n\n" + "Best regards,\nThe VoteFlow Team");
        mailSender.send(message);
    }
}
