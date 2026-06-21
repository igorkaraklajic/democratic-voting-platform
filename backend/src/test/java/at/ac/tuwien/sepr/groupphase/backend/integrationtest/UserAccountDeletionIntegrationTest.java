package at.ac.tuwien.sepr.groupphase.backend.integrationtest;

import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.entity.VerificationCode;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.OptionRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.UserRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.VerificationCodeRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.VoterRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.ElectionService;
import at.ac.tuwien.sepr.groupphase.backend.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.OffsetDateTime;

import static at.ac.tuwien.sepr.groupphase.backend.basetest.ElectionTestFactory.anElection;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public class UserAccountDeletionIntegrationTest {

    private static final String ACCOUNT_EMAIL = "account-to-delete@example.com";

    @Autowired
    private UserService userService;

    @Autowired
    private ElectionService electionService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ElectionRepository electionRepository;

    @Autowired
    private VerificationCodeRepository verificationCodeRepository;

    @Autowired
    private VoterRepository voterRepository;

    @Autowired
    private OptionRepository optionRepository;

    @BeforeEach
    public void beforeEach() {
        cleanDatabase();
    }

    @AfterEach
    public void afterEach() {
        cleanDatabase();
    }

    @Test
    public void givenAccountWithScheduledAndActiveElections_whenDeletingAccount_thenOwnedElectionDataIsDeleted()
        throws ValidationListException {
        ApplicationUser account = createUser(ACCOUNT_EMAIL);
        ApplicationUser otherAccount = createUser("other-account@example.com");

        Election scheduledElection = createElection(account, "Scheduled election", "scheduled-voter@example.com");
        Election activeElection = createElection(account, "Active election", "active-voter@example.com");
        activeElection.setStatus(ElectionStatus.ACTIVE);
        electionRepository.saveAndFlush(activeElection);

        Election otherElection = createElection(otherAccount, "Other election", "other-voter@example.com");
        verificationCodeRepository.save(
            new VerificationCode("123456", account.getId(), OffsetDateTime.now().plusHours(1))
        );

        userService.deleteAccount(ACCOUNT_EMAIL);

        assertAll(
            () -> assertFalse(userRepository.existsById(account.getId())),
            () -> assertFalse(electionRepository.existsById(scheduledElection.getId())),
            () -> assertFalse(electionRepository.existsById(activeElection.getId())),
            () -> assertEquals(1, voterRepository.count()),
            () -> assertEquals(2, optionRepository.count()),
            () -> assertTrue(electionRepository.findByCreatorId(account.getId()).isEmpty()),
            () -> assertTrue(verificationCodeRepository.findAll().isEmpty()),
            () -> assertTrue(userRepository.existsById(otherAccount.getId())),
            () -> assertTrue(electionRepository.existsById(otherElection.getId()))
        );
    }

    private ApplicationUser createUser(String email) {
        ApplicationUser user = new ApplicationUser(email, "Test User", "encoded-password");
        user.setEnabled(true);
        return userRepository.saveAndFlush(user);
    }

    private Election createElection(ApplicationUser creator, String title, String voterEmail)
        throws ValidationListException {
        Long electionId = electionService.createElection(
            anElection()
                .withTitle(title)
                .withVoterEmails(voterEmail)
                .build(),
            creator.getEmail()
        ).electionId();

        return electionRepository.findById(electionId).orElseThrow();
    }

    private void cleanDatabase() {
        electionRepository.deleteAll();
        verificationCodeRepository.deleteAll();
        userRepository.deleteAll();
    }
}
