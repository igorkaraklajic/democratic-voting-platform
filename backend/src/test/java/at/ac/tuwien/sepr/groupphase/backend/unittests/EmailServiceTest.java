package at.ac.tuwien.sepr.groupphase.backend.unittests;

import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.service.EmailService;
import at.ac.tuwien.sepr.groupphase.backend.service.impl.EmailServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class EmailServiceTest {

    private static final String FRONTEND_URL = "https://vote.example.com";
    private static final String ADMIN_NAME = "Election Admin";
    private static final String ADMIN_EMAIL = "admin@example.com";

    private JavaMailSender mailSender;
    private EmailService emailService;
    private ApplicationUser admin;

    @BeforeEach
    void setUp() {
        mailSender = mock(JavaMailSender.class);
        emailService = new EmailServiceImpl(mailSender, FRONTEND_URL);

        admin = new ApplicationUser(ADMIN_EMAIL, ADMIN_NAME, "ABC");
        admin.setEnabled(true);
    }

    @Test
    void sendCustomEmailFormatsInvitationAndIncludesAdministratorContact() {
        Voter recipient = voter("recipient@example.com", "recipient-fingerprint");
        Voter transferredVoter = voter("delegator@example.com", "delegator-fingerprint");

        emailService.sendCustomEmails(List.of(
            new EmailService.CustomEmailRequest(
                recipient,
                "Board election",
                "Dear members,\nplease cast your vote.",
                List.of(transferredVoter),
                false,
                admin
        )));

        String body = captureSentMessage().getText();

        assertAll(
            () -> assertTrue(body.startsWith("Dear members,\nplease cast your vote.")),
            () -> assertTrue(body.contains(FRONTEND_URL + "/verify?fingerprint=recipient-fingerprint")),
            () -> assertTrue(body.contains("delegator@example.com")),
            () -> assertTrue(body.contains("transfer")),
            () -> assertTrue(body.contains(FRONTEND_URL + "/verify?fingerprint=delegator-fingerprint")),
            () -> assertTrue(body.endsWith("Best regards,\n" + ADMIN_NAME + "\n" + ADMIN_EMAIL)),
            () -> assertEquals(VoterStatus.INVITED, recipient.getStatus())
        );
    }

    @Test
    void sendCustomEmailUsesRealLineBreaksInTransferNotification() {
        Voter transferringVoter = voter("delegator@example.com", "delegator-fingerprint");
        Voter recipient = voter("recipient@example.com", "recipient-fingerprint");


        emailService.sendCustomEmails(List.of(
            new EmailService.CustomEmailRequest(
                transferringVoter,
                "Board election",
                "Dear members,\nplease cast your vote.",
                List.of(recipient),
                true,
                admin
            )));

        String body = captureSentMessage().getText();

        assertFalse(body.contains("\\n"));
        assertTrue(body.contains("Your vote has been transferred to recipient@example.com.\n\n"));
        assertTrue(body.contains("\nadmin@example.com"));
        assertEquals(VoterStatus.INVITED, transferringVoter.getStatus());
    }

    @Test
    void buildElectionInvitationPreviewIncludesAdministratorContact() {
        String preview = emailService.buildElectionInvitationPreviewText(
            "Please vote.", admin);

        assertTrue(preview.contains(FRONTEND_URL + "/verify?fingerprint=preview-voter-fingerprint"));
        assertTrue(preview.endsWith("Best regards,\nElection Admin\nadmin@example.com"));
    }

    private SimpleMailMessage captureSentMessage() {
        ArgumentCaptor<SimpleMailMessage[]> captor = ArgumentCaptor.forClass(SimpleMailMessage[].class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage[] sentMessages = captor.getValue();
        return sentMessages[0];
    }

    private Voter voter(String email, String fingerprint) {
        return new Voter(null, null, email, VoterStatus.PENDING, fingerprint);
    }
}
