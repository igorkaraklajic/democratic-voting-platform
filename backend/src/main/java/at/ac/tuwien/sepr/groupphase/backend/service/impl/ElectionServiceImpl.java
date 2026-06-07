package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.ElectionContainer;
import at.ac.tuwien.sepr.groupphase.backend.ElectionGuardService;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionContextDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionDecryptDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.result.ElectionResultsDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.result.OptionResultDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.result.QuestionResultDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.exception.NotFoundException;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.entity.EncryptedBallotEntity;
import at.ac.tuwien.sepr.groupphase.backend.entity.Option;
import at.ac.tuwien.sepr.groupphase.backend.entity.Question;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import at.ac.tuwien.sepr.groupphase.backend.mapper.ElectionMapper;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.UserRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.VoterRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.ElectionService;
import electionguard.ballot.DecryptedTallyOrBallot;
import electionguard.ballot.DecryptedTallyOrBallot.Contest;
import electionguard.ballot.DecryptedTallyOrBallot.Selection;
import electionguard.ballot.Manifest;
import electionguard.keyceremony.KeyCeremonyTrustee;
import electionguard.tally.AccumulateTally;
import electionguard.util.ErrorMessages;
import jakarta.transaction.Transactional;
import jakarta.validation.ValidationException;
import kotlin.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ElectionServiceImpl implements ElectionService {

    private static final Logger log = LoggerFactory.getLogger(ElectionServiceImpl.class);
    private static final SecureRandom secureRandom = new SecureRandom();
    private final ElectionRepository electionRepository;
    private final ElectionMapper electionMapper;
    private final ElectionValidator electionValidator;
    private final ElectionGuardService electionGuardService;
    private final VoterRepository voterRepository;
    private final UserRepository userRepository;

    public ElectionServiceImpl(ElectionRepository electionRepository,
                               ElectionMapper electionMapper,
                               ElectionValidator electionValidator,
                               ElectionGuardService electionGuardService,
                               VoterRepository voterRepository,
                               UserRepository userRepository) {
        this.electionRepository = electionRepository;
        this.electionMapper = electionMapper;
        this.electionValidator = electionValidator;
        this.electionGuardService = electionGuardService;
        this.voterRepository = voterRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public ElectionContextDto getElectionById(long id, String creatorEmail) throws NotFoundException {
        ApplicationUser creator = userRepository.findByEmailIgnoreCase(creatorEmail)
            .orElseThrow(() -> new NotFoundException("creator not found"));

        Election election = electionRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Election not found"));

        if (!election.getCreatorId().equals(creator.getId())) {
            throw new ValidationException("Election created by someone else. Permission denied");
        }

        return electionMapper.toContextDto(election);
    }

    @Override
    @Transactional
    public List<ElectionContextDto> getElectionsByCreator(String creatorEmail) {
        ApplicationUser creator = userRepository.findByEmailIgnoreCase(creatorEmail)
            .orElseThrow(() -> new NotFoundException("creator not found"));

        return electionRepository.findByCreatorId(creator.getId())
            .stream()
            .map(electionMapper::toContextDto)
            .toList();
    }

    @Override
    @Transactional
    public ElectionResponseDto updateElection(long id, ElectionCreateDto toUpdate, String creatorEmail) throws NotFoundException, ValidationListException {
        log.trace("updateElection({}, {})", id, toUpdate);

        ApplicationUser creator = userRepository.findByEmailIgnoreCase(creatorEmail)
            .orElseThrow(() -> new NotFoundException("Creator not found"));


        if (!electionRepository.existsById(id)) {
            throw new NotFoundException("Election not found");
        }
        Election old = electionRepository.getReferenceById(id);

        ArrayList<String> message = new ArrayList<>();

        if (!old.getCreatorId().equals(creator.getId())) {
            message.add("Election created by someone else. Permission denied");
        }

        if (!old.getStatus().equals(ElectionStatus.SCHEDULED)) {
            message.add("Election cant be updated after start");
        }
        if (!message.isEmpty()) {
            throw new ValidationListException("Validation failed", message);
        }

        electionValidator.validate(toUpdate);

        Election election = electionMapper.toEntity(toUpdate);

        election.setId(id);
        election.setStatus(ElectionStatus.SCHEDULED);
        election.setCreatorId(creator.getId());
        if (old.getContainer() != null) {
            election.setContainer(old.getContainer());
        }
        setQuestionsAndOptions(election);
        createVotersByElection(election);

        Election savedElection = electionRepository.save(election);
        return getElectionResponseDtoFromElection(toUpdate, savedElection);
    }

    private void createVotersByElection(Election election) {
        if (election.getVoters() != null) {
            for (Voter voter : election.getVoters()) {
                voter.setElection(election);
                voter.setStatus(VoterStatus.PENDING);
                byte[] bytes = new byte[32];
                secureRandom.nextBytes(bytes);
                String fingerprint = HexFormat.of().formatHex(bytes);
                voter.setVoterFingerprint(fingerprint);
            }
        }
    }

    /**
    this tells every question what its corresponding election is
    and every option what its corresponding question is.
     */
    private void setQuestionsAndOptions(Election election) {
        if (election.getQuestions() != null) {
            for (Question question : election.getQuestions()) {
                question.setElection(election);
                if (question.getOptions() != null) {
                    for (Option option : question.getOptions()) {
                        option.setQuestion(question);
                    }
                }
            }
        }
    }

    @Override
    @Transactional
    public ElectionResponseDto createElection(ElectionCreateDto toCreate, String creatorEmail) throws ValidationListException {
        log.trace("createElection({})",  toCreate);

        ApplicationUser currentCreator = userRepository.findByEmailIgnoreCase(creatorEmail)
                .orElseThrow(() -> new NotFoundException("creator not found"));

        electionValidator.validate(toCreate);

        Election election = electionMapper.toEntity(toCreate);

        //If user tries to send different creatorId, this overwrites it with real creatorId.
        election.setCreatorId(currentCreator.getId());

        setQuestionsAndOptions(election);
        createVotersByElection(election);
        election.setStatus(ElectionStatus.SCHEDULED);

        Election savedElection = electionRepository.save(election);
        return getElectionResponseDtoFromElection(toCreate, savedElection);
    }


    /**
     * Initializes the ElectionGuard cryptographic container, links it to the election.
     * and saves the finalized entity to the database before mapping it to a response DTO.
     *
     * @param toCreate the Data Transfer Object containing the initial setup configuration for the election
     * @param election the core election database entity being prepared for initialization and storage
     * @return an ElectionResponseDto containing the saved election data and generated cryptographic trustee details
     */
    private ElectionResponseDto getElectionResponseDtoFromElection(ElectionCreateDto toCreate, Election election) {

        Pair<ElectionContainer, KeyCeremonyTrustee> result = electionGuardService.initializeElection(toCreate);
        ElectionContainer electionContainer = result.getFirst();
        KeyCeremonyTrustee secretKey = result.getSecond();
        election.setContainer(electionContainer);

        return electionMapper.toResponseDto(election, electionGuardService.createKeyCeremonyTrustee(secretKey));
    }

    @Override
    @Transactional
    public ElectionResultsDto getElectionResults(ElectionDecryptDto electionDecryptDto, String creatorEmail) throws NotFoundException, ValidationException {

        ApplicationUser creator = userRepository.findByEmailIgnoreCase(creatorEmail)
            .orElseThrow(() -> new NotFoundException("creator not found"));


        Election election =  electionRepository.getReferenceById(electionDecryptDto.electionId());

        if (!election.getCreatorId().equals(creator.getId())) {
            throw new ValidationException("Election created by someone else. Permission denied");
        }


        if (!election.getStatus().equals(ElectionStatus.CLOSED)) {
            throw new ValidationException("Election has not been closed yet");
        }

        List<EncryptedBallotEntity> ballots = election.getEncryptedBallots();
        AccumulateTally accumulateTally = electionGuardService.createTally(election.getContainer());

        for (EncryptedBallotEntity entity : ballots) {
            ErrorMessages tallyErrors = new ErrorMessages("TallyError", 1);
            boolean success = accumulateTally.addCastBallot(entity.getEncryptedBallot(), tallyErrors);

            if (!success) {
                throw new RuntimeException("Failed to add ballot: " + tallyErrors);
            }
        }

        DecryptedTallyOrBallot result = electionGuardService.decrypt(accumulateTally, electionDecryptDto.secretKey(), election.getContainer().getInitialized());
        if (result == null) {
            throw new ValidationException("Could not decrypt the tally with the provided secret key");
        }

        return new ElectionResultsDto(
            election.getId(),
            election.getTitle(),
            election.getDescription(),
            election.getStartAt(),
            election.getEndAt(),
            mapQuestionResults(election, result)
        );
    }

    private List<QuestionResultDto> mapQuestionResults(Election election, DecryptedTallyOrBallot result) {
        // ElectionGuard returns only its own IDs. The persisted manifest sequence is the bridge back to DB rows.
        List<Question> questionsByManifestOrder = election.getQuestions().stream()
            .sorted(Comparator.comparing(Question::getId, Comparator.nullsLast(Comparator.naturalOrder())))
            .toList();
        Map<String, Manifest.ContestDescription> manifestContestsById = election.getContainer().getManifest().getContests().stream()
            .collect(Collectors.toMap(Manifest.ContestDescription::getContestId, Function.identity()));

        return result.getContests().stream()
            .map(contest -> mapQuestionResult(contest, questionsByManifestOrder, manifestContestsById))
            .toList();
    }

    private QuestionResultDto mapQuestionResult(Contest contest, List<Question> questionsByManifestOrder,
                                                Map<String, Manifest.ContestDescription> manifestContestsById) {
        Manifest.ContestDescription manifestContest = manifestContestsById.get(contest.getContestId());
        if (manifestContest == null) {
            throw new IllegalStateException("No manifest contest found for ElectionGuard id " + contest.getContestId());
        }

        Question question = getByManifestSequence(questionsByManifestOrder, manifestContest.getSequenceOrder(), "question", contest.getContestId());

        return new QuestionResultDto(
            question.getId(),
            question.getText(),
            question.getType(),
            question.getMinChoices(),
            question.getMaxChoices(),
            mapOptionResults(contest, manifestContest, question)
        );
    }

    private List<OptionResultDto> mapOptionResults(Contest contest, Manifest.ContestDescription manifestContest, Question question) {
        List<Option> optionsByManifestOrder = question.getOptions().stream()
            .sorted(Comparator.comparing(Option::getId, Comparator.nullsLast(Comparator.naturalOrder())))
            .toList();
        Map<String, Manifest.SelectionDescription> manifestSelectionsById = manifestContest.getSelections().stream()
            .collect(Collectors.toMap(Manifest.SelectionDescription::getSelectionId, Function.identity()));

        return contest.getSelections().stream()
            .map(selection -> mapOptionResult(selection, optionsByManifestOrder, manifestSelectionsById))
            .toList();
    }

    private OptionResultDto mapOptionResult(Selection selection, List<Option> optionsByManifestOrder,
                                            Map<String, Manifest.SelectionDescription> manifestSelectionsById) {
        Manifest.SelectionDescription manifestSelection = manifestSelectionsById.get(selection.getSelectionId());
        if (manifestSelection == null) {
            throw new IllegalStateException("No manifest selection found for ElectionGuard id " + selection.getSelectionId());
        }

        Option option = getByManifestSequence(optionsByManifestOrder, manifestSelection.getSequenceOrder(), "option", selection.getSelectionId());

        return new OptionResultDto(
            option.getId(),
            option.getText(),
            selection.getTally()
        );
    }

    private <T> T getByManifestSequence(List<T> databaseEntities, int sequenceOrder, String entityName, String electionGuardId) {
        if (sequenceOrder < 1 || sequenceOrder > databaseEntities.size()) {
            throw new IllegalStateException(
                "Cannot map ElectionGuard " + entityName + " id " + electionGuardId + " with sequence " + sequenceOrder + " to a database " + entityName
            );
        }
        return databaseEntities.get(sequenceOrder - 1);
    }

    @Override
    @Transactional
    public void deleteElection(long id, String creatorEmail) throws NotFoundException, ValidationListException {
        log.trace("deleteElection({})", id);
        ApplicationUser creator = userRepository.findByEmailIgnoreCase(creatorEmail)
            .orElseThrow(() -> new NotFoundException("creator not found"));

        Election election = electionRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Election not found"));

        if (!election.getCreatorId().equals(creator.getId())) {
            throw new ValidationException("Election created by someone else. Permission denied");
        }

        electionValidator.validateDelete(election);

        electionRepository.delete(election);
    }
}
