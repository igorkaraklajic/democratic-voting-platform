package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.config.CryptoConstants;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionContextDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResultsRequestDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionUpdateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.ElectionMailPreviewDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.result.ElectionResultsDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.result.OptionEncryptedResultDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.result.QuestionResultDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.entity.EncryptedVoteEntity;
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
import at.ac.tuwien.sepr.groupphase.backend.service.ElectionService;
import at.ac.tuwien.sepr.groupphase.backend.service.ElectionValidator;
import at.ac.tuwien.sepr.groupphase.backend.service.EmailService;
import jakarta.transaction.Transactional;
import jakarta.validation.ValidationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigInteger;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ElectionServiceImpl implements ElectionService {

    private static final Logger log = LoggerFactory.getLogger(ElectionServiceImpl.class);
    private static final SecureRandom secureRandom = new SecureRandom();
    private final ElectionRepository electionRepository;
    private final ElectionMapper electionMapper;
    private final ElectionValidator electionValidator;
    private final UserRepository userRepository;
    private final EmailService emailService;

    public ElectionServiceImpl(ElectionRepository electionRepository,
                               ElectionMapper electionMapper,
                               ElectionValidator electionValidator,
                               UserRepository userRepository,
                               EmailService emailService) {
        this.electionRepository = electionRepository;
        this.electionMapper = electionMapper;
        this.electionValidator = electionValidator;
        this.userRepository = userRepository;
        this.emailService = emailService;
    }

    @Override
    @Transactional
    public ElectionContextDto getElectionById(long id, String creatorEmail) throws NotFoundException {
        log.trace("getElectionById(id={}, creatorEmail={})", id, creatorEmail);

        ApplicationUser creator = userRepository.findByEmailIgnoreCase(creatorEmail)
            .orElseThrow(() -> new NotFoundException("creator not found"));

        Election election = electionRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Election not found"));

        if (!election.getCreatorId().equals(creator.getId())) {
            log.warn("Rejected election read for electionId={} by non-owner creatorId={}", id, creator.getId());
            throw new ValidationException("Election created by someone else. Permission denied");
        }

        return electionMapper.toContextDto(election);
    }

    @Override
    @Transactional
    public List<ElectionContextDto> getElectionsByCreator(String creatorEmail) {
        log.trace("getElectionsByCreator(creatorEmail={})", creatorEmail);

        ApplicationUser creator = userRepository.findByEmailIgnoreCase(creatorEmail)
            .orElseThrow(() -> new NotFoundException("creator not found"));

        return electionRepository.findByCreatorId(creator.getId())
            .stream()
            .map(electionMapper::toContextDto)
            .toList();
    }

    @Override
    @Transactional
    public ElectionResponseDto updateElection(long id, ElectionUpdateDto toUpdate, String creatorEmail) throws NotFoundException, ValidationListException {
        log.trace("updateElection(id={}, creatorEmail={}, questions={}, voters={})");

        ApplicationUser creator = userRepository.findByEmailIgnoreCase(creatorEmail)
            .orElseThrow(() -> new NotFoundException("Creator not found"));

        Election existing = electionRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Election not found"));

        ArrayList<String> message = new ArrayList<>();

        if (!existing.getCreatorId().equals(creator.getId())) {
            log.warn("Rejected election update for electionId={} by non-owner creatorId={}", id, creator.getId());
            message.add("Election created by someone else. Permission denied");
        }

        if (!existing.getStatus().equals(ElectionStatus.SCHEDULED)) {
            log.warn("Rejected election update for electionId={} with status={}", id, existing.getStatus());
            message.add("Election cant be updated after start");
        }
        if (!message.isEmpty()) {
            throw new ValidationListException("Validation failed", message);
        }

        electionValidator.validateForUpdate(toUpdate);

        Election mapped = electionMapper.toEntity(toUpdate);

        // The election keeps its id, creator and (scheduled) status. Everything the
        // creator is allowed to change is replaced with the incoming payload. The
        // creatorId is never taken from the request, so it cannot be reassigned.
        existing.setTitle(mapped.getTitle());
        existing.setDescription(mapped.getDescription());
        existing.setStartAt(mapped.getStartAt());
        existing.setEndAt(mapped.getEndAt());
        existing.setCustomMail(mapped.getCustomMail());
        existing.setTransfers(toUpdate.transfers());
        existing.setStatus(ElectionStatus.SCHEDULED);

        existing.getQuestions().clear();
        if (mapped.getQuestions() != null) {
            existing.getQuestions().addAll(mapped.getQuestions());
        }
        existing.getVoters().clear();
        if (mapped.getVoters() != null) {
            existing.getVoters().addAll(mapped.getVoters());
        }

        setQuestionsAndOptions(existing);
        createVotersByElection(existing);

        Election saved = electionRepository.save(existing);
        log.info("Updated election id={} for creatorId={}", saved.getId(), creator.getId());

        return new ElectionResponseDto(saved.getId());
    }

    private void createVotersByElection(Election election) {
        log.trace("createVotersByElection(electionId={}, voters={})",
            election.getId(), election.getVoters() == null ? 0 : election.getVoters().size());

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
        log.trace("setQuestionsAndOptions(electionId={}, questions={})",
            election.getId(), election.getQuestions() == null ? 0 : election.getQuestions().size());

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
        log.trace("createElection(creatorEmail={}, questions={}, voters={})",
            creatorEmail, toCreate.questions().size(), toCreate.voters().size());

        ApplicationUser currentCreator = userRepository.findByEmailIgnoreCase(creatorEmail)
            .orElseThrow(() -> new NotFoundException("creator not found"));

        electionValidator.validateForCreate(toCreate);

        Election election = electionMapper.toEntity(toCreate);

        //If user tries to send different creatorId, this overwrites it with real creatorId.
        election.setCreatorId(currentCreator.getId());

        setQuestionsAndOptions(election);
        createVotersByElection(election);
        election.setStatus(ElectionStatus.SCHEDULED);
        election.setPublicKey(toCreate.publicKey());

        Election savedElection = electionRepository.save(election);

        log.info("Created election id={} for creatorId={}", savedElection.getId(), currentCreator.getId());
        return new ElectionResponseDto(savedElection.getId());

    }


    @Override
    @Transactional
    public ElectionResultsDto getElectionResults(ElectionResultsRequestDto electionResultsRequestDto, String creatorEmail) throws NotFoundException, ValidationException {
        log.trace("getElectionResults(electionId={}, creatorEmail={})", electionResultsRequestDto.electionId(), creatorEmail);

        ApplicationUser creator = userRepository.findByEmailIgnoreCase(creatorEmail)
            .orElseThrow(() -> new NotFoundException("creator not found"));


        Election election =  electionRepository.getReferenceById(electionResultsRequestDto.electionId());

        if (!election.getCreatorId().equals(creator.getId())) {
            log.warn("Rejected result read for electionId={} by non-owner creatorId={}", election.getId(), creator.getId());
            throw new ValidationException("Election created by someone else. Permission denied");
        }


        if (!election.getStatus().equals(ElectionStatus.CLOSED)) {
            log.warn("Rejected result read for electionId={} with status={}", election.getId(), election.getStatus());
            throw new ValidationException("Election has not been closed yet");
        }

        List<EncryptedBallotEntity> ballots = election.getEncryptedBallots() == null ? List.of() : election.getEncryptedBallots();
        int eligibleVoterCount = electionMapper.calculateEligibleVoterCount(election);
        int castBallotCount = ballots.size();
        float voterTurnout = eligibleVoterCount == 0 ? 0.0f : (float) castBallotCount / eligibleVoterCount;

        // This code creates a mapping where each key is an Option ID
        // and the value is a list of all votes cast for that specific option across all ballots.
        Map<Long, List<EncryptedVoteEntity>> votesByOption = ballots.stream()
            .flatMap(ballot -> ballot.getVotes().stream())
            .collect(Collectors.groupingBy(vote -> vote.getOption().getId()));

        BigInteger p = CryptoConstants.valP;

        ArrayList<QuestionResultDto> questionResults = new ArrayList<>();

        // this big loop multiplies all ballots for each option and creates the dto.
        for (Question question : election.getQuestions()) {
            ArrayList<OptionEncryptedResultDto> optionResults = new ArrayList<>();

            for (Option option : question.getOptions()) {
                long optionId = option.getId();

                List<EncryptedVoteEntity> votesForSpecificOption = votesByOption.getOrDefault(optionId, List.of());

                BigInteger aggregatedX = BigInteger.ONE;
                BigInteger aggregatedY = BigInteger.ONE;

                for (EncryptedVoteEntity vote : votesForSpecificOption) {
                    aggregatedX = aggregatedX.multiply(new BigInteger(vote.getCiphertextX())).mod(p);
                    aggregatedY = aggregatedY.multiply(new BigInteger(vote.getCiphertextY())).mod(p);
                }

                optionResults.add(new OptionEncryptedResultDto(
                    option.getId(), option.getText(), aggregatedX.toString(), aggregatedY.toString()));
            }

            questionResults.add(new QuestionResultDto(question.getId(), question.getText(), question.getType(),
                question.getMinChoices(), question.getMaxChoices(), optionResults));
        }

        log.debug("Aggregated encrypted results for electionId={} with ballots={}", election.getId(), ballots.size());
        ElectionResultsDto resultDto = new ElectionResultsDto(election.getId(), election.getTitle(),
            election.getDescription(), election.getStartAt(), election.getEndAt(),
            eligibleVoterCount, castBallotCount, voterTurnout, questionResults);

        return resultDto;
    }

    @Override
    @Transactional
    public void deleteElection(long id, String creatorEmail) throws NotFoundException, ValidationListException {
        log.trace("deleteElection(id={}, creatorEmail={})", id, creatorEmail);

        ApplicationUser creator = userRepository.findByEmailIgnoreCase(creatorEmail)
            .orElseThrow(() -> new NotFoundException("creator not found"));

        Election election = electionRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Election not found"));

        if (!election.getCreatorId().equals(creator.getId())) {
            log.warn("Rejected election delete for electionId={} by non-owner creatorId={}", id, creator.getId());
            throw new ValidationException("Election created by someone else. Permission denied");
        }

        electionValidator.validateDelete(election);

        electionRepository.delete(election);
        log.info("Deleted election id={} for creatorId={}", id, creator.getId());
    }

    @Override
    public ElectionMailPreviewDto getElectionMailPreview(String customMail, String creatorMail) {
        log.trace("getElectionMailPreview()");
        ApplicationUser creator = userRepository.findByEmailIgnoreCase(creatorMail)
            .orElseThrow(() -> new NotFoundException("creator not found"));
        ElectionMailPreviewDto preview = new ElectionMailPreviewDto(emailService.buildElectionInvitationPreviewText(customMail, creator));
        return preview;
    }

}
