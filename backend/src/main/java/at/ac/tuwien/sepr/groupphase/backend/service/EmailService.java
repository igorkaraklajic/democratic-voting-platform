package at.ac.tuwien.sepr.groupphase.backend.service;

import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.entity.VerificationCode;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;

import java.util.List;

public interface EmailService {

    /**
     * Recipient and content of a single custom election mail.
     *
     * @param voter recipient of the mail; set to INVITED once the mail has been sent
     * @param subject subject of the mail
     * @param customBody custom message body specified by the election administrator
     * @param transferredEmails which voters transferred their mails to this voter.
     * @param hasTransferredVote whether this mail notifies the recipient that their own vote was transferred away
     */
    record CustomEmailRequest(Voter voter, String subject, String customBody,
                              List<Voter> transferredEmails, boolean hasTransferredVote,
                              ApplicationUser creator) {
    }

    /**
     * Sends custom election mails in batches, reusing a single mail-server connection per batch.
     * instead of opening one per recipient. Each voter is marked INVITED if its mail has been sent.
     *
     * @param requests the mails to send
     */
    void sendCustomEmails(List<CustomEmailRequest> requests);

    /**
     * Builds the invitation text shown in the admin preview.
     *
     * @param customBody custom text entered by the election administrator
     * @return complete mail body with a non-functional preview fingerprint
     */
    String buildElectionInvitationPreviewText(String customBody, ApplicationUser creator);

    /**
     * Sends an account confirmation mail containing the given verification code.
     *
     * @param to recipient address
     * @param code the verification code to include
     */
    void sendAccountConfirmationMail(String to, VerificationCode code);
}
