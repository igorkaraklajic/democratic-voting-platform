package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import jakarta.transaction.Transactional;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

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
            + "http://192.168.88.226:5173/verify?fingerprint="
            + voter.getVoterFingerprint()
            + baseTextPost;
    }

}
