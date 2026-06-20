package at.ac.tuwien.sepr.groupphase.backend.integrationtest;

import at.ac.tuwien.sepr.groupphase.backend.entity.VerificationCode;
import at.ac.tuwien.sepr.groupphase.backend.service.EmailService;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class EmailServiceIntegrationTest {

    // Starts a fake SMTP server on port 3025 automatically before this test runs
    @RegisterExtension
    static GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP);

    @Autowired
    private EmailService emailService; // Real Spring-injected service, no mocks

    @Test
    void verifyRealSpringMailConfigurationWorks() throws Exception {
        String recipient = "integration-test@example.com";
        VerificationCode code = new VerificationCode();
        code.setCode("INT_1234");

        // triggers the JavaMailSender over localhost network
        emailService.sendAccountConfirmationMail(recipient, code);

        //Read the email out of the local network buffer
        MimeMessage[] receivedMessages = greenMail.getReceivedMessages();
        assertEquals(1, receivedMessages.length);

        MimeMessage mail = receivedMessages[0];
        assertEquals("Confirmation mail", mail.getSubject());
        assertEquals(recipient, mail.getAllRecipients()[0].toString());

        String content = mail.getContent().toString();
        assertTrue(content.contains("Confirmation Code: INT_1234"));
    }
}