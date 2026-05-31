package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.entity.VerificationCode;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private final JavaMailSender mailSender;
    private final String url = "http://localhost:5173";

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Sends a custom mail with content specified by administrator of the election.
     *
     * @param voter voter as recipient of the mail
     * @param subject subject of the mail
     * @param customBody the custom message of the mail
     */
    //This method should not be transactional, because sent emails can't be rolled back, so to prevent the sending of the same email multiple times
    public void sendCustomEmail(Voter voter, String subject, String customBody) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom("VoteFlow");
        message.setTo(voter.getEmail());
        message.setSubject(subject);
        if (customBody != null &&  !customBody.isBlank()) {
            message.setText(customBody + "\n\n" + baseText(voter));
        } else {
            message.setText(baseText(voter));
        }
        mailSender.send(message);
        voter.setStatus(VoterStatus.INVITED);
    }

    private final String baseText(Voter voter) {
        final String baseTextPre = "Click on this Link to Vote:\n";
        final String baseTextPost = "\n\nDo not forward this email to others. \n\n Best regards,\nVoteFlow";

        return baseTextPre
            + url + "/verify?fingerprint="
            + voter.getVoterFingerprint()
            + baseTextPost;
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
            + "\nYou may enter the code here: " + url + "/code"
            + "\n\n" + "Best regards,\nThe VoteFlow Team");
        mailSender.send(message);
    }
}
