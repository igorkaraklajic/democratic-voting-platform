package at.ac.tuwien.sepr.groupphase.backend.unittests;

import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.entity.VerificationCode;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.service.EmailService;
import at.ac.tuwien.sepr.groupphase.backend.service.impl.EmailServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    private static final String ADMIN_NAME = "Election Admin";
    private static final String ADMIN_EMAIL = "admin@example.com";

    private EmailService emailService;
    private ApplicationUser admin;

    private final String FRONTEND_URL = "http://localhost:4200"; //Mock address

    @BeforeEach
    void setUp() {
        mailSender = mock(JavaMailSender.class);
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("messages");
        messageSource.setDefaultEncoding("UTF-8");
        emailService = new EmailServiceImpl(mailSender, FRONTEND_URL, messageSource);

        admin = new ApplicationUser(ADMIN_EMAIL, ADMIN_NAME, "ABC");
        admin.setEnabled(true);
    }

    @Test
    void sendCustomEmail_WhenNoTransferredVote_ShouldSendInvitationAndSetStatusToInvited() {

        Voter voter = new Voter();
        voter.setEmail("voter@example.com");
        voter.setVoterFingerprint("fingerprint-123");
        voter.setStatus(VoterStatus.PENDING);

        String subject = "Election 2026";
        String customBody = "Please join our election.";

        emailService.sendCustomEmails(List.of(
            new EmailService.CustomEmailRequest(
                voter,
                subject,
                customBody,
                List.of(),
                false,
                admin
            )));

        //catches the email object
        ArgumentCaptor<SimpleMailMessage[]> messageCaptor = ArgumentCaptor.forClass(SimpleMailMessage[].class);
        verify(mailSender, times(1)).send(messageCaptor.capture());

        SimpleMailMessage sentMessage = messageCaptor.getValue()[0];
        assertEquals("voter@example.com", sentMessage.getTo()[0]);
        assertEquals("Election 2026", sentMessage.getSubject());

        String body = sentMessage.getText();
        assertTrue(body.contains("Please join our election."));
        assertTrue(body.contains(FRONTEND_URL + "/verify?fingerprint=fingerprint-123"));

        assertEquals(VoterStatus.INVITED, voter.getStatus());
    }

    @Test
    void sendCustomEmail_WhenHasTransferredVote_ShouldSendTransferMessage() {
        Voter voter = new Voter();
        voter.setEmail("proxy@example.com");

        Voter originalVoter = new Voter();
        originalVoter.setEmail("original@example.com");
        List<Voter> transferred = List.of(originalVoter);

        emailService.sendCustomEmails(List.of(
            new EmailService.CustomEmailRequest(
                voter,
                null,
                null,
                transferred,
                true,
                admin
            )));

        //captures created mail object
        ArgumentCaptor<SimpleMailMessage[]> messageCaptor = ArgumentCaptor.forClass(SimpleMailMessage[].class);
        verify(mailSender, times(1)).send(messageCaptor.capture());

        SimpleMailMessage sentMessage = messageCaptor.getValue()[0];
        String body = sentMessage.getText();

        assertTrue(body.contains("Your vote has been transferred to original@example.com"));
        assertEquals(VoterStatus.INVITED, voter.getStatus());
    }

    @Test
    void sendAccountConfirmationMail_ShouldSendCorrectDetails() {
        String recipient = "admin@example.com";
        VerificationCode code = new VerificationCode();
        code.setCode("SECRET_1234");

        emailService.sendAccountConfirmationMail(recipient, code);

        ArgumentCaptor<SimpleMailMessage> messageCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(1)).send(messageCaptor.capture());

        SimpleMailMessage sentMessage = messageCaptor.getValue();
        assertEquals("admin@example.com", sentMessage.getTo()[0]);
        assertEquals("Confirmation mail", sentMessage.getSubject());

        String body = sentMessage.getText();
        assertTrue(body.contains("Confirmation Code: SECRET_1234"));
        assertTrue(body.contains(FRONTEND_URL + "/code"));
    }

    @Test
    void buildElectionInvitationPreviewText_ShouldUsePreviewFingerprint() {
        String previewText = emailService.buildElectionInvitationPreviewText("Hello Admins", admin);

        // This is a pure functional method return, no mock verification needed!
        assertTrue(previewText.contains("Hello Admins"));
        assertTrue(previewText.contains("fingerprint=preview-voter-fingerprint"));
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