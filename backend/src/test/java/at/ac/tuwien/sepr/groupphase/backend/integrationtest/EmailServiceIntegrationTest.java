package at.ac.tuwien.sepr.groupphase.backend.integrationtest;

import at.ac.tuwien.sepr.groupphase.backend.entity.VerificationCode;
import at.ac.tuwien.sepr.groupphase.backend.service.EmailService;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class EmailServiceIntegrationTest {

    @RegisterExtension
    static GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP);

    @Autowired
    private EmailService emailService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Test
    void verifyRealSpringMailConfigurationWorks() throws Exception {
        String recipient = "integration-test@example.com";
        VerificationCode code = new VerificationCode();
        code.setCode("INT_1234");

        emailService.sendAccountConfirmationMail(recipient, code);

        MimeMessage[] receivedMessages = greenMail.getReceivedMessages();

        assertEquals(1, receivedMessages.length, "Es wurde nicht genau eine E-Mail empfangen");

        MimeMessage mail = receivedMessages[0];
        String content = mail.getContent().toString();

        assertAll("Eigenschaften der empfangenen Netzwerk-E-Mail prüfen",
            () -> assertEquals("Confirmation mail", mail.getSubject(), "Der E-Mail-Betreff ist falsch"),
            () -> assertEquals(recipient, mail.getAllRecipients()[0].toString(), "Der E-Mail-Empfänger stimmt nicht"),
            () -> assertTrue(content.contains("Confirmation Code: INT_1234"), "Der Bestätigungscode fehlt im E-Mail-Inhalt"),
            () -> assertTrue(content.contains(frontendUrl + "/code"), "Der Code-Link fehlt im E-Mail-Inhalt")
        );
    }
}