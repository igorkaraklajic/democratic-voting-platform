package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.entity.VerificationCode;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String PREVIEW_FINGERPRINT = "preview-voter-fingerprint";
    private final JavaMailSender mailSender;
    private final String frontendUrl;

    public EmailService(JavaMailSender mailSender, @Value("${app.frontend-url}") String frontendUrl) {
        this.mailSender = mailSender;
        this.frontendUrl = frontendUrl;
    }

    /**
     * Sends a custom mail with content specified by administrator of the election.
     *
     * @param voter voter as recipient of the mail
     * @param subject subject of the mail
     * @param customBody the custom message of the mail
     */
    //This method should not be transactional, because sent emails can't be rolled back, so to prevent the sending of the same email multiple times
    public void sendCustomEmail(Voter voter, String subject, String customBody, List<Voter> transferredEmails, Boolean hasTransferredVote) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom("VoteFlow");
        message.setTo(voter.getEmail());
        message.setSubject(subject);
        if (!hasTransferredVote) {
            message.setText(buildElectionInvitationText(customBody, voter.getVoterFingerprint(), transferredEmails));
        } else {
            message.setText(baseTextTransfer(transferredEmails.getFirst()));
        }
        mailSender.send(message);
        voter.setStatus(VoterStatus.INVITED);
    }

    /**
     * Builds the final invitation text shown in the admin preview.
     *
     * @param customBody custom text entered by the election administrator
     * @return complete mail body with a non-functional preview fingerprint
     */
    public String buildElectionInvitationPreviewText(String customBody) {
        return buildElectionInvitationText(customBody, PREVIEW_FINGERPRINT, List.of());
    }

    private String buildElectionInvitationText(String customBody, String voterFingerprint, List<Voter> transferredEmails) {
        if (customBody != null && !customBody.isBlank()) {
            return customBody + "\n\n" + baseTextInvitation(voterFingerprint, transferredEmails);
        }
        return baseTextInvitation(voterFingerprint, transferredEmails);
    }

    private String baseTextInvitation(String voterFingerprint, List<Voter> transferredEmails) {
        final String baseTextPre = "Click on this Link to Vote:\n";
        final String baseTextPost = "\n\nDo not forward this email to others. \n\n Best regards,\nVoteFlow";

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

    private String baseTextTransfer(Voter voter) {
        return "Your vote has been transferred to " + voter.getEmail() + "\n\n" + "In case of a mistake please contact the administrator of the election" + "\n\n" + "Do not forward this email to others. \\n\\n Best regards,\\nVoteFlow\"";
    }

    public void sendAccountConfirmationMail(String to, VerificationCode code) {
        log.trace("Sending confirmation mail to {}", to);
        log.warn("Code: {}", code.getCode()); //TODO delete this line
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
