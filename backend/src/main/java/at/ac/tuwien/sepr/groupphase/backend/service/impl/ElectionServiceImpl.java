package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.ElectionContainer;
import at.ac.tuwien.sepr.groupphase.backend.ElectionGuardService;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionContextDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.SecretKeyDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionDecryptDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionTallyResultsDto;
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
import electionguard.keyceremony.KeyCeremonyTrustee;
import electionguard.tally.AccumulateTally;
import electionguard.util.ErrorMessages;
import jakarta.transaction.Transactional;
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
    private final EncryptedBallotEntityRepository encryptedBallotEntityRepository;

    public ElectionServiceImpl(ElectionRepository electionRepository,
                               ElectionMapper electionMapper,
                               ElectionValidator electionValidator,
                               ElectionGuardService electionGuardService,
                               VoterRepository voterRepository,
                               EncryptedBallotEntityRepository encryptedBallotEntityRepository) {
        this.electionRepository = electionRepository;
        this.electionMapper = electionMapper;
        this.electionValidator = electionValidator;
        this.electionGuardService = electionGuardService;
        this.voterRepository = voterRepository;
        this.encryptedBallotEntityRepository = encryptedBallotEntityRepository;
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



        setQuestionsAndOptions(election);


        ///TODO:  check if this code clock is correct
        Pair<ElectionContainer, KeyCeremonyTrustee> result = electionGuardService.initializeElection(toUpdate);
        ElectionContainer electionContainer = result.getFirst();
        KeyCeremonyTrustee secretKey = result.getSecond();
        election.setContainer(electionContainer);

        Election updated = electionRepository.save(election);
        SecretKeyDto secretKeyDto = new SecretKeyDto(
            secretKey.getId(),
            secretKey.getXCoordinate(),
            secretKey.getNguardians(),
            secretKey.getQuorum()
        );

        return electionMapper.toResponseDto(updated, secretKeyDto);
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
        if (election.getVoters() != null) {
            for (Voter voter : election.getVoters()) {
                voter.setElection(election);
                voter.setStatus(VoterStatus.PENDING);

                //creating fingerprint
                byte[] bytes = new byte[32];
                secureRandom.nextBytes(bytes);
                String fingerprint = HexFormat.of().formatHex(bytes);
                voter.setVoterFingerprint(fingerprint);
                voterRepository.save(voter);
            }
        }

        election.setStatus(ElectionStatus.SCHEDULED);
        setQuestionsAndOptions(election);

        Pair<ElectionContainer, KeyCeremonyTrustee> result = electionGuardService.initializeElection(toCreate);
        ElectionContainer electionContainer = result.getFirst();
        KeyCeremonyTrustee secretKey = result.getSecond();
        election.setContainer(electionContainer);

        Election created = electionRepository.save(election);
        SecretKeyDto secretKeyDto = new SecretKeyDto(
            secretKey.getId(),
            secretKey.getXCoordinate(),
            secretKey.getNguardians(),
            secretKey.getQuorum()
        );
        return electionMapper.toResponseDto(created, secretKeyDto);
    }

    @Override
    @Transactional
    public ElectionTallyResultsDto getElectionResults(ElectionDecryptDto electionDecryptDto) throws NotFoundException, ValidationException {
        Election election =  electionRepository.getReferenceById(electionDecryptDto.electionId());
        if (!election.getStatus().equals(ElectionStatus.ACTIVE)) {
            throw new ValidationException("Election either doesn't exist or had already been decrypted");
        }
        if (!election.getCreatorId().equals(electionDecryptDto.adminId())) {
            throw new ValidationException("The provided admin doesn't have the authority to decrypt the tally");
        }

        List<EncryptedBallotEntity> entities = encryptedBallotEntityRepository.findByElection_Id(electionDecryptDto.electionId());
        AccumulateTally accumulateTally = electionGuardService.createTally(election.getContainer());

        for (EncryptedBallotEntity entity : entities) {
            ErrorMessages tallyErrors = new ErrorMessages("TallyError", 1);
            boolean success = accumulateTally.addCastBallot(entity.getEncryptedBallot(), tallyErrors);

            if (!success) {
                throw new RuntimeException("Failed to add ballot: " + tallyErrors);
            }
        }

        return new ElectionTallyResultsDto(electionGuardService.decrypt(accumulateTally, electionDecryptDto.secretKey(), election.getContainer().getInitialized()));
    }

    @Override
    @Transactional
    public void deleteElection(long id) throws NotFoundException {
        log.trace("deleteElection({})", id);

        Election election = electionRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Election not found"));

        electionRepository.delete(election);
    }
}
