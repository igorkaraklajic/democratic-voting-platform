
package at.ac.tuwien.sepr.groupphase.backend.unittests;

import at.ac.tuwien.sepr.groupphase.backend.dto.create.TransferCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.UserRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.EmailService;
import at.ac.tuwien.sepr.groupphase.backend.service.impl.ElectionProcessor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ElectionProcessorTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ElectionRepository electionRepository;

    @Mock
    private EmailService emailService;

    private static final String ADMIN_NAME = "Election Admin";
    private static final String ADMIN_EMAIL = "admin@example.com";

    private ApplicationUser admin;

    @BeforeEach
    void setUp() {
        admin = new ApplicationUser(ADMIN_EMAIL, ADMIN_NAME, "ABC");
        admin.setEnabled(true);
    }


    @InjectMocks
    private ElectionProcessor electionProcessor;

    @Test
    void startSingleElection_ShouldSetActiveAndSendMails() {
        // Arrange
        long electionId = 1L;
        Election election = new Election();
        election.setId(electionId);
        election.setStatus(ElectionStatus.SCHEDULED);
        election.setVoters(List.of());
        election.setTransfers(List.of());

        when(electionRepository.getReferenceById(electionId)).thenReturn(election);

        electionProcessor.startSingleElection(electionId);

        assertEquals(ElectionStatus.ACTIVE, election.getStatus());
        verify(electionRepository, times(1)).save(election);
    }

    @Test
    void sendMailsToPendingVoters_WithAVoteTransfer_ShouldSendCorrectMailsToBothProxyAndTransferor() {

        Election election = new Election();
        election.setTitle("Main Election");
        election.setCustomMail("Please vote.");

        //Create the transferor (Alice)
        Voter transferor = new Voter();
        transferor.setEmail("alice@example.com");
        transferor.setStatus(VoterStatus.PENDING);

        //Create the proxy (Bob)
        Voter proxy = new Voter();
        proxy.setEmail("bob@example.com");
        proxy.setStatus(VoterStatus.PENDING);

        election.setVoters(List.of(transferor, proxy));

        //Alice transfers her vote TO Bob
        TransferCreateDto transfer = new TransferCreateDto("alice@example.com", "bob@example.com");
        election.setTransfers(List.of(transfer));

        electionProcessor.sendMailsToPendingVoters(election);

        ArgumentCaptor<List<EmailService.CustomEmailRequest>> requestCaptor = ArgumentCaptor.forClass(List.class);

        verify(emailService, times(1)).sendCustomEmails(requestCaptor.capture());
        List<EmailService.CustomEmailRequest> allInvocations = requestCaptor.getValue();

        EmailService.CustomEmailRequest aliceRequest = allInvocations.get(0);
        EmailService.CustomEmailRequest bobRequest = allInvocations.get(1);


        assertAll(
            () -> assertEquals(2, allInvocations.size()),

            () -> assertEquals(proxy, bobRequest.voter()),
            () -> assertEquals("Main Election", bobRequest.subject()),
            () -> assertEquals("Please vote.", bobRequest.customBody()),
            () -> assertEquals(List.of(transferor), bobRequest.transferredEmails()),
            () -> assertFalse(bobRequest.hasTransferredVote()),

            () -> assertEquals(transferor, aliceRequest.voter()),
            () -> assertEquals("Main Election", aliceRequest.subject()),
            () -> assertEquals("Please vote.", aliceRequest.customBody()),
            () -> assertEquals(List.of(proxy), aliceRequest.transferredEmails()),
            () -> assertTrue(aliceRequest.hasTransferredVote())
        );

    }
}