package at.ac.tuwien.sepr.groupphase.backend.integrationtest;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionDecryptDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.OptionBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.QuestionBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.VoterBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.OptionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.QuestionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.VoterCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.QuestionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.VoterValidationResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.result.ElectionResultsDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.result.QuestionResultDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.QuestionType;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.EncryptedBallotEntityRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.VoterRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.ElectionService;
import at.ac.tuwien.sepr.groupphase.backend.service.VoterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public class ElectionResultsMappingIntegrationTest {

    private static final long CREATOR_ID = 1L;

    @Autowired
    private ElectionService electionService;

    @Autowired
    private VoterService voterService;

    @Autowired
    private ElectionRepository electionRepository;

    @Autowired
    private VoterRepository voterRepository;

    @Autowired
    private EncryptedBallotEntityRepository encryptedBallotEntityRepository;

    @BeforeEach
    public void beforeEach() {
        encryptedBallotEntityRepository.deleteAll();
        voterRepository.deleteAll();
        electionRepository.deleteAll();
    }

    /// TODO change tests to send jwt token to endpoint to varify creater.
    /// check election endpoint methods for reference, now is one more expected argument
    /**
    @Test
    public void givenElectionWithVote_whenGettingResults_thenQuestionAndOptionDatabaseIdsAreReturned() throws Exception {
        ElectionResponseDto createdElection = electionService.createElection(createElection());
        Voter voter = voterRepository.findAll().getFirst();
        VoterValidationResponseDto validationResponse = voterService.validateVoterFingerprint(voter.getVoterFingerprint());
        QuestionResponseDto question = validationResponse.questions().getFirst();

        voterService.castBallot(new VoterBallotDto(
            validationResponse.voterToken(),
            createdElection.electionId(),
            List.of(new QuestionBallotDto(
                question.id(),
                List.of(
                    new OptionBallotDto(question.options().getFirst().id(), 1),
                    new OptionBallotDto(question.options().get(1).id(), 0)
                )
            ))
        ));

        ElectionResultsDto results = electionService.getElectionResults(new ElectionDecryptDto(
            CREATOR_ID,
            createdElection.electionId(),
            createdElection.secretKey()
        ));

        QuestionResultDto questionResult = results.questions().getFirst();

        assertEquals(createdElection.electionId(), results.electionId());
        assertEquals(question.id(), questionResult.questionId());
        assertEquals("Should this proposal pass?", questionResult.text());
        assertEquals(question.options().getFirst().id(), questionResult.options().getFirst().optionId());
        assertEquals("Yes", questionResult.options().getFirst().text());
        assertEquals(1, questionResult.options().getFirst().numOfVotes());
    }

    private ElectionCreateDto createElection() {
        return new ElectionCreateDto(
            CREATOR_ID,
            "Mapping Test Election",
            "Election result mapping integration test",
            OffsetDateTime.now().plusHours(1),
            OffsetDateTime.now().plusHours(2),
            List.of(new QuestionCreateDto(
                "Should this proposal pass?",
                QuestionType.SINGLE_CHOICE,
                1,
                1,
                List.of(
                    new OptionCreateDto("Yes"),
                    new OptionCreateDto("No")
                )
            )),
            List.of(new VoterCreateDto("voter@example.com")),
            "Please vote."
        );
    }
     */
}
