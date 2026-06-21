package at.ac.tuwien.sepr.groupphase.backend.unittests;

import at.ac.tuwien.sepr.groupphase.backend.config.CryptoConstants;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.BlankProofDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.DisjunctiveZkpDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.OptionBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.OverallZkpDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.QuestionBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.VoterBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.VoterValidationResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.entity.Option;
import at.ac.tuwien.sepr.groupphase.backend.entity.Question;
import at.ac.tuwien.sepr.groupphase.backend.entity.QuestionType;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import at.ac.tuwien.sepr.groupphase.backend.repository.EncryptedBallotEntityRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.OptionRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.VoterRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.ZkpVerificationService;
import at.ac.tuwien.sepr.groupphase.backend.service.impl.VoterServiceImpl;
import jakarta.validation.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class VoterServiceTest {

    private VoterRepository voterRepository;
    private EncryptedBallotEntityRepository encryptedBallotEntityRepository;
    private ZkpVerificationService zkpVerificationService;
    private DisjunctiveZkpDto zkp;
    private OverallZkpDto OAZkp;
    private BlankProofDto BProof;

    private VoterServiceImpl voterService;

    private static final String VALID_FINGERPRINT = "voter-fingerprint-123";
    private static final String VALID_TOKEN = "session-token-uuid";
    private static final Long ELECTION_ID = 42L;


    @BeforeEach
    public void setUp() {
        voterRepository = Mockito.mock(VoterRepository.class);
        encryptedBallotEntityRepository = Mockito.mock(EncryptedBallotEntityRepository.class);
        zkpVerificationService = Mockito.mock(ZkpVerificationService.class);
        OptionRepository optionRepository = Mockito.mock(OptionRepository.class);

        voterService = new VoterServiceImpl(
            voterRepository,
            encryptedBallotEntityRepository,
            zkpVerificationService,
            optionRepository
        );

        zkp = new DisjunctiveZkpDto(
            new String[] { "e0", "e1" },
            new String[] { "s0", "s1" }
        );

        OAZkp = new OverallZkpDto(
            new String[] { "A1", "A2" },
            new String[] { "B1", "B2" },
            "10", "20"
        );

        BProof = new BlankProofDto(
            "e0", "s0","esig",
            "ssig", "az",
            "bz", "as", "bs"
        );
    }

    // ----- happy path -----

    @Test
    public void givenValidFingerprint_whenValidateVoterFingerprint_thenReturnsSessionTokenAndElectionDetails() {
        Voter voter = createMockVoter(VoterStatus.INVITED);
        when(voterRepository.findByVoterFingerprint(VALID_FINGERPRINT)).thenReturn(Optional.of(voter));

        VoterValidationResponseDto response = voterService.validateVoterFingerprint(VALID_FINGERPRINT);

        assertAll(
            () -> assertEquals(ELECTION_ID, response.id()),
            () -> assertEquals("Test Election", response.title()),
            () -> assertNotNull(voter.getVotingToken()),
            () -> assertNotNull(voter.getTokenExpiry())
        );
        verify(voterRepository).save(voter);
    }

    @Test
    public void givenValidBallot_whenCastBallot_thenVoterStatusUpdatedAndBallotSaved() {
        Voter voter = createMockVoter(VoterStatus.INVITED);
        voter.setVotingToken(VALID_TOKEN);
        voter.setTokenExpiry(OffsetDateTime.now().plusMinutes(10));

        when(voterRepository.findByVotingToken(VALID_TOKEN)).thenReturn(Optional.of(voter));
        // Mock ZKP-Verification on true for happy path
        when(zkpVerificationService.verifyGeneralizedDisjunctiveZkp(
            any(BigInteger.class),
            anyString(),
            anyString(),
            any(),
            any(BigInteger.class),
            anyInt(),
            anyInt()
        )).thenReturn(true);

        when(zkpVerificationService.verifyOverallZkp(
            any(BigInteger.class),
            any(),
            any(BigInteger.class),
            anyLong()
        )).thenReturn(true);

        VoterBallotDto ballotDto = createMockBallotDto(VALID_TOKEN);

        assertDoesNotThrow(() -> voterService.castBallot(ballotDto));

        assertAll(
            () -> assertEquals(VoterStatus.VOTED, voter.getStatus()),
            () -> assertNull(voter.getVotingToken()),
            () -> assertNull(voter.getTokenExpiry())
        );
        verify(voterRepository).save(voter);
        verify(encryptedBallotEntityRepository).save(any());
    }

    // ----- validation violations (Fingerprint Validation) -----

    @Test
    public void givenNonExistentFingerprint_whenValidateFingerprint_thenThrowsValidationException() {
        when(voterRepository.findByVoterFingerprint("unknown")).thenReturn(Optional.empty());

        ValidationException exception = assertThrows(ValidationException.class, () ->
            voterService.validateVoterFingerprint("unknown")
        );
        assertEquals("Voter not found", exception.getMessage());
    }

    @Test
    public void givenVoterAlreadyVoted_whenValidateFingerprint_thenThrowsValidationException() {
        Voter voter = createMockVoter(VoterStatus.VOTED);
        when(voterRepository.findByVoterFingerprint(VALID_FINGERPRINT)).thenReturn(Optional.of(voter));

        ValidationException exception = assertThrows(ValidationException.class, () ->
            voterService.validateVoterFingerprint(VALID_FINGERPRINT)
        );
        assertEquals("Voter has already voted for this election", exception.getMessage());
    }

    // ----- validation violations (Cast Ballot Session/Status) -----

    @Test
    public void givenMissingToken_whenCastBallot_thenThrowsValidationException() {
        VoterBallotDto ballotDto = createMockBallotDto("");

        ValidationException exception = assertThrows(ValidationException.class, () ->
            voterService.castBallot(ballotDto)
        );
        assertEquals("Invalid session: No voting token provided.", exception.getMessage());
    }

    @Test
    public void givenExpiredToken_whenCastBallot_thenClearsTokenAndThrowsValidationException() {
        Voter voter = createMockVoter(VoterStatus.INVITED);
        voter.setVotingToken(VALID_TOKEN);
        voter.setTokenExpiry(OffsetDateTime.now().minusMinutes(1)); // expired

        when(voterRepository.findByVotingToken(VALID_TOKEN)).thenReturn(Optional.of(voter));

        VoterBallotDto ballotDto = createMockBallotDto(VALID_TOKEN);

        ValidationException exception = assertThrows(ValidationException.class, () ->
            voterService.castBallot(ballotDto)
        );
        assertAll(
            () -> assertEquals("Your voting session has expired. Please reload the link from your email.", exception.getMessage()),
            () -> assertNull(voter.getVotingToken()),
            () -> assertNull(voter.getTokenExpiry())
        );
        verify(voterRepository).save(voter);
    }

    @Test
    public void givenVoterStatusNotInvited_whenCastBallot_thenThrowsValidationException() {
        Voter voter = createMockVoter(VoterStatus.VOTED);
        voter.setVotingToken(VALID_TOKEN);
        voter.setTokenExpiry(OffsetDateTime.now().plusMinutes(10));

        when(voterRepository.findByVotingToken(VALID_TOKEN)).thenReturn(Optional.of(voter));

        VoterBallotDto ballotDto = createMockBallotDto(VALID_TOKEN);

        ValidationException exception = assertThrows(ValidationException.class, () ->
            voterService.castBallot(ballotDto)
        );
        assertEquals("Vote has already been cast.", exception.getMessage());
    }

    // ----- validation violations (Crypto / ZKP Proofs) -----

    @Test
    public void givenFailedDisjunctiveZkp_whenCastBallot_thenThrowsValidationListException() {
        Voter voter = createMockVoter(VoterStatus.INVITED);
        voter.setVotingToken(VALID_TOKEN);
        voter.setTokenExpiry(OffsetDateTime.now().plusMinutes(10));

        when(voterRepository.findByVotingToken(VALID_TOKEN)).thenReturn(Optional.of(voter));
        // ZKP false
        when(zkpVerificationService.verifyGeneralizedDisjunctiveZkp(
            any(BigInteger.class),
            anyString(),
            anyString(),
            any(),
            any(BigInteger.class),
            anyInt(),
            anyInt()
        )).thenReturn(false);

        when(zkpVerificationService.verifyOverallZkp(
            any(BigInteger.class),
            any(),
            any(BigInteger.class),
            anyLong()
        )).thenReturn(true);
        VoterBallotDto ballotDto = createMockBallotDto(VALID_TOKEN);

        ValidationListException exception = assertThrows(ValidationListException.class, () ->
            voterService.castBallot(ballotDto)
        );
        org.junit.jupiter.api.Assertions.assertTrue(exception.getMessage().contains("Casting the Vote Failed"));

    }

    @Test
    public void givenNegativeCiphertext_whenCastBallot_thenThrowsValidationListException() {
        Voter voter = createMockVoter(VoterStatus.INVITED);
        voter.setVotingToken(VALID_TOKEN);
        voter.setTokenExpiry(OffsetDateTime.now().plusMinutes(10));

        when(voterRepository.findByVotingToken(VALID_TOKEN)).thenReturn(Optional.of(voter));
        when(zkpVerificationService.verifyGeneralizedDisjunctiveZkp(
            any(BigInteger.class),
            anyString(),
            anyString(),
            any(),
            any(BigInteger.class),
            anyInt(),
            anyInt()
        )).thenReturn(true);

        when(zkpVerificationService.verifyOverallZkp(
            any(BigInteger.class),
            any(),
            any(BigInteger.class),
            anyLong()
        )).thenReturn(true);


        // invalid, negative cipher "-5"
        OptionBallotDto invalidOption = new OptionBallotDto(1L, "-5", "10", zkp);
        QuestionBallotDto questionDto = new QuestionBallotDto(1L, "MULTIPLE_CHOICE", 1, 2, List.of(invalidOption), null, null);
        VoterBallotDto ballotDto = new VoterBallotDto(VALID_TOKEN, ELECTION_ID, List.of(questionDto));

        ValidationListException exception = assertThrows(ValidationListException.class, () ->
            voterService.castBallot(ballotDto)
        );
        org.junit.jupiter.api.Assertions.assertTrue(
            exception.getMessage().contains("Option ciphertext components must be positive")
        );
    }

    // -----Voter cant vote on closed election, voter cant vote on other election than intended-----

    @Test
    public void givenClosedElection_whenValidateFingerprint_thenThrowsValidationException() {
        Voter voter = createMockVoter(VoterStatus.INVITED, new ArrayList<>());
        voter.getElection().setStatus(ElectionStatus.CLOSED);

        when(voterRepository.findByVoterFingerprint(VALID_FINGERPRINT)).thenReturn(Optional.of(voter));

        ValidationException exception = assertThrows(ValidationException.class, () ->
            voterService.validateVoterFingerprint(VALID_FINGERPRINT)
        );
        assertEquals("Election is already closed", exception.getMessage());
    }

    @Test
    public void givenClosedElection_whenCastBallot_thenThrowsValidationException() {
        Voter voter = createMockVoter(VoterStatus.INVITED);
        voter.setVotingToken(VALID_TOKEN);
        voter.setTokenExpiry(OffsetDateTime.now().plusMinutes(10));
        voter.getElection().setStatus(ElectionStatus.CLOSED);

        when(voterRepository.findByVotingToken(VALID_TOKEN)).thenReturn(Optional.of(voter));
        VoterBallotDto ballotDto = createMockBallotDto(VALID_TOKEN);

        ValidationException exception = assertThrows(ValidationException.class, () ->
            voterService.castBallot(ballotDto)
        );
        assertEquals("Election is already closed", exception.getMessage());
    }

    @Test
    public void givenDuplicateQuestionIdsInBallot_whenCastBallot_thenThrowsValidationException() {
        Voter voter = createMockVoter(VoterStatus.INVITED);
        voter.setVotingToken(VALID_TOKEN);
        voter.setTokenExpiry(OffsetDateTime.now().plusMinutes(10));

        when(voterRepository.findByVotingToken(VALID_TOKEN)).thenReturn(Optional.of(voter));

        // DTO manipulated: 2 times same quesion-ID (1L)
        OptionBallotDto option = new OptionBallotDto(1L, "10", "20", zkp);
        QuestionBallotDto q1 = new QuestionBallotDto(1L, "SINGLE_CHOICE", 1, 2, List.of(option), OAZkp, BProof);
        QuestionBallotDto q2 = new QuestionBallotDto(1L, "SINGLE_CHOICE", 1, 2, List.of(option), OAZkp, BProof);
        VoterBallotDto ballotDto = new VoterBallotDto(VALID_TOKEN, ELECTION_ID, List.of(q1, q2));

        ValidationException exception = assertThrows(ValidationException.class, () ->
            voterService.castBallot(ballotDto)
        );
        assertTrue(exception.getMessage().contains("Duplicate ID found in request"));
    }

    @Test
    public void givenForeignElectionQuestionsInBallot_whenCastBallot_thenThrowsValidationException() {
        // real election only has id 1
        Question realQuestion = new Question();
        realQuestion.setId(1L);

        Voter voter = createMockVoter(VoterStatus.INVITED, new ArrayList<>(List.of(realQuestion)));
        voter.setVotingToken(VALID_TOKEN);
        voter.setTokenExpiry(OffsetDateTime.now().plusMinutes(10));

        when(voterRepository.findByVotingToken(VALID_TOKEN)).thenReturn(Optional.of(voter));

        // if attacker tries to put different election id 999
        OptionBallotDto option = new OptionBallotDto(1L, "10", "20", zkp);
        QuestionBallotDto fraudQuestion = new QuestionBallotDto(999L, "SINGLE_CHOICE", 1, 2, List.of(option), OAZkp, BProof);
        VoterBallotDto ballotDto = new VoterBallotDto(VALID_TOKEN, ELECTION_ID, List.of(fraudQuestion));

        ValidationException exception = assertThrows(ValidationException.class, () ->
            voterService.castBallot(ballotDto)
        );
        assertEquals("The questions provided do not match the election.", exception.getMessage());
    }

    @Test
    public void givenMissingElectionQuestionsInBallot_whenCastBallot_thenThrowsValidationException() {
        // Wahl verlangt Antworten für Frage 1 und Frage 2
        Question q1 = new Question(); q1.setId(1L);
        Question q2 = new Question(); q2.setId(2L);

        Voter voter = createMockVoter(VoterStatus.INVITED, new ArrayList<>(List.of(q1, q2)));
        voter.setVotingToken(VALID_TOKEN);
        voter.setTokenExpiry(OffsetDateTime.now().plusMinutes(10));

        when(voterRepository.findByVotingToken(VALID_TOKEN)).thenReturn(Optional.of(voter));

        // DTO enthält aber manipuliert nur eine Frage (Unterversorgung)
        OptionBallotDto option = new OptionBallotDto(1L, "10", "20", zkp);
        QuestionBallotDto ballotQuestion = new QuestionBallotDto(1L, "SINGLE_CHOICE", 1, 2, List.of(option), OAZkp, BProof);
        VoterBallotDto ballotDto = new VoterBallotDto(VALID_TOKEN, ELECTION_ID, List.of(ballotQuestion));

        ValidationException exception = assertThrows(ValidationException.class, () ->
            voterService.castBallot(ballotDto)
        );
        assertEquals("The questions provided do not match the election.", exception.getMessage());
    }


    // ----- Hilfsmethoden für Mock-Daten -----

    private Voter createMockVoter(VoterStatus status, List<Question> questions) {
        Election election = new Election();
        election.setId(ELECTION_ID);
        election.setTitle("Test Election");
        election.setDescription("Test Description");
        election.setPublicKey("123456789");
        election.setStatus(ElectionStatus.ACTIVE); // default ACTIVE for Happy-Paths
        election.setQuestions(questions != null ? questions : new ArrayList<>());

        Voter voter = new Voter();
        voter.setId(1L);
        voter.setStatus(status);
        voter.setElection(election);
        voter.setVoterFingerprint(VALID_FINGERPRINT);
        return voter;
    }

    private Voter createMockVoter(VoterStatus status) {
        Option option = new Option();
        option.setId(1L);
        option.setText("Option 1");

        Question question = new Question();
        question.setId(1L);
        question.setText("Test Frage?");
        question.setType(QuestionType.SINGLE_CHOICE);
        question.setMinChoices(1);
        question.setMaxChoices(1);
        question.setOptions(new ArrayList<>(List.of(option)));

        return createMockVoter(status, new ArrayList<>(List.of(question)));
    }

    private VoterBallotDto createMockBallotDto(String token) {
        OptionBallotDto option = new OptionBallotDto(1L, "10", "20", zkp);
        QuestionBallotDto question = new QuestionBallotDto(1L, "SINGLE_CHOICE", 1, 2, List.of(option), OAZkp, BProof);
        return new VoterBallotDto(token, ELECTION_ID, List.of(question));
    }
}