package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.ElectionContainer;
import at.ac.tuwien.sepr.groupphase.backend.ElectionGuardService;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionContextDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.result.ElectionResultsDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionDecryptDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.result.OptionResultDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.result.QuestionResultDto;
import at.ac.tuwien.sepr.groupphase.backend.exception.NotFoundException;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.Question;
import at.ac.tuwien.sepr.groupphase.backend.entity.Option;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.entity.EncryptedBallotEntity;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import at.ac.tuwien.sepr.groupphase.backend.mapper.ElectionMapper;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.EncryptedBallotEntityRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.VoterRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.ElectionService;
import electionguard.ballot.DecryptedTallyOrBallot;
import electionguard.keyceremony.KeyCeremonyTrustee;
import electionguard.tally.AccumulateTally;
import electionguard.util.ErrorMessages;
import jakarta.transaction.Transactional;
import jakarta.validation.ValidatorFactory;
import kotlin.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.validation.ValidationException;
import org.springframework.stereotype.Service;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

@Service
public class ElectionServiceImpl implements ElectionService {

    private static final Logger log = LoggerFactory.getLogger(ElectionServiceImpl.class);
    private static final SecureRandom secureRandom = new SecureRandom();
    private final ElectionRepository electionRepository;
    private final ElectionMapper electionMapper;
    private final ElectionValidator electionValidator;
    private final ElectionGuardService electionGuardService;
    private final VoterRepository voterRepository;
    private final ValidatorFactory validatorFactory;

    public ElectionServiceImpl(ElectionRepository electionRepository,
                               ElectionMapper electionMapper,
                               ElectionValidator electionValidator,
                               ElectionGuardService electionGuardService,
                               VoterRepository voterRepository,
                               EncryptedBallotEntityRepository encryptedBallotEntityRepository, ValidatorFactory validatorFactory) {
        this.electionRepository = electionRepository;
        this.electionMapper = electionMapper;
        this.electionValidator = electionValidator;
        this.electionGuardService = electionGuardService;
        this.voterRepository = voterRepository;
        this.validatorFactory = validatorFactory;
    }

    @Override
    @Transactional
    public ElectionContextDto getElectionById(long id) throws NotFoundException {
        return electionRepository.findById(id)
                .map(electionMapper::toContextDto)
                .orElseThrow(() -> new NotFoundException("Election not found"));
    }

    @Override
    @Transactional
    public List<ElectionContextDto> getAllElections() {
        return electionRepository.findAll()
            .stream()
            .map(electionMapper::toContextDto)
            .toList();
    }

    @Override
    @Transactional
    public ElectionResponseDto updateElection(long id, ElectionCreateDto toUpdate) throws NotFoundException, ValidationListException {
        log.trace("updateElection({}, {})", id, toUpdate);

        if (!electionRepository.existsById(id)) {
            throw new NotFoundException("Election not found");
        }
        Election old = electionRepository.getReferenceById(id);

        ArrayList<String> message = new ArrayList<>();

        if (!old.getStatus().equals(ElectionStatus.SCHEDULED)) {
            message.add("Election cant be updated after start");
        }
        if (!old.getCreatorId().equals(toUpdate.creatorId())) {
            message.add("User cannot update election of other User.");
        }
        if (!message.isEmpty()) {
            throw new ValidationListException("Validation failed", message);
        }

        electionValidator.validate(toUpdate);

        Election election = electionMapper.toEntity(toUpdate);
        election.setId(id);
        election.setStatus(ElectionStatus.SCHEDULED);

        createVotersByElection(election);

        return getElectionResponseDtoFromElection(toUpdate, election);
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

                voterRepository.save(voter);
            }
        }
    }

    //this tells every question what its corresponding election is
    //and every option what its corresponding question is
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
    public ElectionResponseDto createElection(ElectionCreateDto toCreate) throws ValidationListException {
        log.trace("createElection({})",  toCreate);
        electionValidator.validate(toCreate);

        Election election = electionMapper.toEntity(toCreate);
        createVotersByElection(election);

        election.setStatus(ElectionStatus.SCHEDULED);
        return getElectionResponseDtoFromElection(toCreate, election);
    }

    private ElectionResponseDto getElectionResponseDtoFromElection(ElectionCreateDto toCreate, Election election) {
        setQuestionsAndOptions(election);

        Pair<ElectionContainer, KeyCeremonyTrustee> result = electionGuardService.initializeElection(toCreate);
        ElectionContainer electionContainer = result.getFirst();
        KeyCeremonyTrustee secretKey = result.getSecond();
        election.setContainer(electionContainer);

        Election created = electionRepository.save(election);

        return electionMapper.toResponseDto(created, electionGuardService.createKeyCeremonyTrustee(secretKey));
    }

    @Override
    @Transactional
    public ElectionResultsDto getElectionResults(ElectionDecryptDto electionDecryptDto) throws NotFoundException, ValidationException {
        Election election =  electionRepository.getReferenceById(electionDecryptDto.electionId());
        if (!election.getStatus().equals(ElectionStatus.CLOSED)) {
            throw new ValidationException("Election has not been closed yet");
        }
        if (!election.getCreatorId().equals(electionDecryptDto.creatorId())) {
            throw new ValidationException("The provided admin doesn't have the authority to decrypt the tally");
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
        return new ElectionResultsDto(
            result.getId(),
            result.getContests().stream().map(c -> new QuestionResultDto(
                c.getContestId(),
                c.getSelections().stream().map(s -> new OptionResultDto(s.getSelectionId(), s.getTally())).toList()
            )).toList()
        );
    }

    @Override
    @Transactional
    public void deleteElection(long id) throws NotFoundException, ValidationListException {
        log.trace("deleteElection({})", id);

        Election election = electionRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Election not found"));

        electionValidator.validateDelete(election);

        electionRepository.delete(election);
    }
}
