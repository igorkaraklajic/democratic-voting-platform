package at.ac.tuwien.sepr.groupphase.backend.unittests;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResultsRequestDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.result.ElectionResultsDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.exception.NotFoundException;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.EncryptedBallotEntityRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.UserRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.VoterRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.ElectionService;
import jakarta.validation.ValidationException;
import org.bouncycastle.asn1.x9.OtherInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.OffsetDateTime;
import java.util.List;

import static at.ac.tuwien.sepr.groupphase.backend.basetest.ElectionTestFactory.anElection;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Service-layer tests for the election CRUD logic that is not directly observable at the HTTP layer:
 * status guards, ownership checks, creator preservation and orphan removal of child entities.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public class ElectionServiceTest {

    private static final String CREATOR_EMAIL = "creator@email.com";
    private static final String CREATOR_USERNAME = "creator";
    private static final String OTHER_USER_EMAIL = "other@email.com";
    private static final String OTHER_USERNAME = "other";

    @Autowired
    private ElectionService electionService;

    @Autowired
    private ElectionRepository electionRepository;

    @Autowired
    private VoterRepository voterRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EncryptedBallotEntityRepository encryptedBallotEntityRepository;

    private Long creatorId;

    @BeforeEach
    public void beforeEach() {
        encryptedBallotEntityRepository.deleteAll();
        voterRepository.deleteAll();
        electionRepository.deleteAll();
        userRepository.deleteAll();

        creatorId = saveUser(CREATOR_EMAIL, CREATOR_USERNAME);
    }

    private Long saveUser(String email, String username) {
        ApplicationUser user = new ApplicationUser(email, username, "irrelevant-hash");
        user.setEnabled(true);
        user.setFailedLoginAttempts(0);
        return userRepository.save(user).getId();
    }

    // ----- create -----

    @Test
    public void givenValidElection_whenCreateElection_thenPersistedWithIdScheduledStatusAndCreator() throws Exception {
        ElectionResponseDto response = electionService.createElection(anElection().withTitle("Test Election").build(), CREATOR_EMAIL);

        assertNotNull(response);
        assertNotNull(response.electionId());

        Election persisted = electionRepository.findById(response.electionId()).orElseThrow();
        assertAll(
            () -> assertEquals("Test Election", persisted.getTitle()),
            () -> assertEquals(ElectionStatus.SCHEDULED, persisted.getStatus()),
            () -> assertEquals(creatorId, persisted.getCreatorId()),
            () -> assertEquals(1, electionRepository.count())
        );
    }

    @Test
    public void givenValidElection_whenCreateElection_thenVotersReceiveFingerprintAndPendingStatus() throws Exception {
        electionService.createElection(anElection().build(), CREATOR_EMAIL);

        List<Voter> voters = voterRepository.findAll();
        assertFalse(voters.isEmpty());
        for (Voter voter : voters) {
            assertAll(
                () -> assertEquals(VoterStatus.PENDING, voter.getStatus()),
                () -> assertNotNull(voter.getVoterFingerprint()),
                // fingerprint is 32 random bytes formatted as hex -> 64 characters
                () -> assertEquals(64, voter.getVoterFingerprint().length())
            );
        }
    }

    @Test
    public void givenStartDateInPast_whenCreateElection_thenThrowsValidationListException() {
        ValidationListException ex = assertThrows(ValidationListException.class,
            () -> electionService.createElection(anElection().withStartAt(OffsetDateTime.now().minusHours(1)).build(), CREATOR_EMAIL));
        assertTrue(ex.errors().stream().anyMatch(e -> e.contains("electionStartInPast")));
        assertEquals(0, electionRepository.count());
    }

    @Test
    public void givenEndDateBeforeStartDate_whenCreateElection_thenThrowsValidationListException() {
        ValidationListException ex = assertThrows(ValidationListException.class,
            () -> electionService.createElection(anElection()
                .withStartAt(OffsetDateTime.now().plusHours(2))
                .withEndAt(OffsetDateTime.now().plusHours(1))
                .build(), CREATOR_EMAIL));
        assertTrue(ex.errors().stream().anyMatch(e -> e.contains("electionEndBeforeStart")));
        assertEquals(0, electionRepository.count());
    }

    @Test
    public void givenUnknownCreatorEmail_whenCreateElection_thenThrowsNotFoundException() {
        assertThrows(NotFoundException.class,
            () -> electionService.createElection(anElection().build(), "does-not-exist@email.com"));
        assertEquals(0, electionRepository.count());
    }

    // ----- update -----

    @Test
    public void givenValidUpdate_whenUpdateElection_thenChangesPersistedAndSameIdReturned() throws Exception {
        long id = electionService.createElection(anElection().withTitle("Before").build(), CREATOR_EMAIL).electionId();

        ElectionResponseDto response = electionService.updateElection(id, anElection().withTitle("After").buildUpdate(), CREATOR_EMAIL);

        assertAll(
            () -> assertEquals(id, response.electionId()),
            () -> assertEquals("After", electionRepository.findById(id).orElseThrow().getTitle()),
            () -> assertEquals(1, electionRepository.count())
        );
    }

    @Test
    public void givenUpdate_whenUpdateElection_thenCreatorAndScheduledStatusPreserved() throws Exception {
        long id = electionService.createElection(anElection().build(), CREATOR_EMAIL).electionId();

        electionService.updateElection(id, anElection().withTitle("Changed").buildUpdate(), CREATOR_EMAIL);

        Election persisted = electionRepository.findById(id).orElseThrow();
        assertAll(
            () -> assertEquals(creatorId, persisted.getCreatorId()),
            () -> assertEquals(ElectionStatus.SCHEDULED, persisted.getStatus())
        );
    }

    @Test
    public void givenFewerVoters_whenUpdateElection_thenOldVotersAreOrphanRemoved() throws Exception {
        long id = electionService.createElection(
            anElection().withVoterEmails("a@example.com", "b@example.com", "c@example.com").build(), CREATOR_EMAIL).electionId();
        assertEquals(3, voterRepository.count());

        electionService.updateElection(id, anElection().withVoterEmails("single@example.com").buildUpdate(), CREATOR_EMAIL);

        List<Voter> voters = voterRepository.findAll();
        assertAll(
            () -> assertEquals(1, voters.size()),
            () -> assertEquals("single@example.com", voters.get(0).getEmail()),
            () -> assertEquals(VoterStatus.PENDING, voters.get(0).getStatus())
        );
    }

    @Test
    public void givenNonExistentElection_whenUpdateElection_thenThrowsNotFoundException() {
        assertThrows(NotFoundException.class,
            () -> electionService.updateElection(999_999L, anElection().buildUpdate(), CREATOR_EMAIL));
    }

    @Test
    public void givenElectionOwnedByAnotherUser_whenUpdateElection_thenThrowsValidationListException() throws Exception {
        long id = electionService.createElection(anElection().withTitle("Owned").build(), CREATOR_EMAIL).electionId();
        saveUser(OTHER_USER_EMAIL, OTHER_USERNAME);

        assertThrows(ValidationListException.class,
            () -> electionService.updateElection(id, anElection().withTitle("Hijack").buildUpdate(), OTHER_USER_EMAIL));
        assertEquals("Owned", electionRepository.findById(id).orElseThrow().getTitle());
    }

    @Test
    public void givenActiveElection_whenUpdateElection_thenThrowsValidationListException() throws Exception {
        long id = electionService.createElection(anElection().build(), CREATOR_EMAIL).electionId();
        Election election = electionRepository.findById(id).orElseThrow();
        election.setStatus(ElectionStatus.ACTIVE);
        electionRepository.save(election);

        assertThrows(ValidationListException.class,
            () -> electionService.updateElection(id, anElection().withTitle("Too late").buildUpdate(), CREATOR_EMAIL));
    }

    // ----- delete -----

    @Test
    public void givenExistingElection_whenDeleteElection_thenRemovedWithVoters() throws Exception {
        long id = electionService.createElection(
            anElection().withVoterEmails("a@example.com", "b@example.com").build(), CREATOR_EMAIL).electionId();

        electionService.deleteElection(id, CREATOR_EMAIL);

        assertAll(
            () -> assertEquals(0, electionRepository.count()),
            () -> assertEquals(0, voterRepository.count())
        );
    }

    @Test
    public void givenNonExistentElection_whenDeleteElection_thenThrowsNotFoundException() {
        assertThrows(NotFoundException.class, () -> electionService.deleteElection(999_999L, CREATOR_EMAIL));
    }

    @Test
    public void givenElectionOwnedByAnotherUser_whenDeleteElection_thenThrowsAndElectionRemains() throws Exception {
        long id = electionService.createElection(anElection().build(), CREATOR_EMAIL).electionId();
        saveUser(OTHER_USER_EMAIL, OTHER_USERNAME);

        assertThrows(RuntimeException.class, () -> electionService.deleteElection(id, OTHER_USER_EMAIL));
        assertEquals(1, electionRepository.count());
    }

    @Test
    public void givenActiveElection_whenDeleteElection_thenThrowsValidationListException() throws Exception {
        long id = electionService.createElection(anElection().build(), CREATOR_EMAIL).electionId();
        Election election = electionRepository.findById(id).orElseThrow();
        election.setStatus(ElectionStatus.ACTIVE);
        electionRepository.save(election);

        assertThrows(ValidationListException.class, () -> electionService.deleteElection(id, CREATOR_EMAIL));
        assertEquals(1, electionRepository.count());
    }

    // ----- getElectionResults -----

    @Test
    public void givenClosedElectionOwnedByCreator_whenGetResults_thenReturnAggregatedData() throws Exception {
        long id = electionService.createElection(anElection().build(), CREATOR_EMAIL).electionId();
        Election election = electionRepository.findById(id).orElseThrow();
        election.setStatus(ElectionStatus.CLOSED);
        electionRepository.save(election);

        ElectionResultsDto results = electionService.getElectionResults(
            new ElectionResultsRequestDto(id), CREATOR_EMAIL);

        assertAll(
            () -> assertEquals(id, results.electionId()),
            () -> assertEquals(ElectionStatus.CLOSED, electionRepository.findById(id).orElseThrow().getStatus()),
            () -> assertNotNull(results.questions())
        );
    }

    @Test
    public void givenActiveElection_whenGetResults_thenThrowsValidationException() throws Exception {
        long id = electionService.createElection(anElection().build(), CREATOR_EMAIL).electionId();

        assertThrows(ValidationException.class, () ->
            electionService.getElectionResults(new ElectionResultsRequestDto(id), CREATOR_EMAIL));
    }

    @Test
    public void givenElectionOwnedByOther_whenGetResults_thenThrowsValidationException() throws Exception {
        long id = electionService.createElection(anElection().build(), CREATOR_EMAIL).electionId();
        Election election = electionRepository.findById(id).orElseThrow();
        election.setStatus(ElectionStatus.CLOSED);
        electionRepository.save(election);

        saveUser(OTHER_USER_EMAIL, OTHER_USERNAME);

        assertThrows(ValidationException.class, () ->
            electionService.getElectionResults(new ElectionResultsRequestDto(id), OTHER_USER_EMAIL));
    }
}
