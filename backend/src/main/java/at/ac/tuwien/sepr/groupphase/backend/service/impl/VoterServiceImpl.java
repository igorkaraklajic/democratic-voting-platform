package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.config.CryptoConstants;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.OptionBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.QuestionBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.VoterBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.OptionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.QuestionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.VoterValidationResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.entity.EncryptedBallotEntity;
import at.ac.tuwien.sepr.groupphase.backend.entity.EncryptedVoteEntity;
import at.ac.tuwien.sepr.groupphase.backend.entity.Question;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.exception.BackendErrorCodes;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import at.ac.tuwien.sepr.groupphase.backend.repository.EncryptedBallotEntityRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.OptionRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.UserRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.VoterRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.ZkpVerificationService;
import at.ac.tuwien.sepr.groupphase.backend.service.VoterService;
import jakarta.validation.ValidationException;

import java.math.BigInteger;
import java.security.SecureRandom;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class VoterServiceImpl implements VoterService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Logger log = LoggerFactory.getLogger(VoterServiceImpl.class);
    private final VoterRepository voterRepository;
    private final ZkpVerificationService zkpVerificationService;
    private final OptionRepository optionRepository;
    private final UserRepository userRepository;

    private final EncryptedBallotEntityRepository encryptedBallotEntityRepository;

    public VoterServiceImpl(
        VoterRepository voterRepository,
        EncryptedBallotEntityRepository encryptedBallotEntityRepository,
        ZkpVerificationService zkpVerificationService,
        OptionRepository optionRepository,
        UserRepository userRepository) {
        this.optionRepository = optionRepository;
        this.voterRepository = voterRepository;
        this.zkpVerificationService = zkpVerificationService;
        this.encryptedBallotEntityRepository = encryptedBallotEntityRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public VoterValidationResponseDto validateVoterFingerprint(String fingerprint) {
        log.trace("validateVoterFingerprint(fingerprintPresent={})", fingerprint != null && !fingerprint.isBlank());

        Voter voter = voterRepository.findByVoterFingerprint(fingerprint)
            .orElseThrow(() -> new ValidationException(BackendErrorCodes.VOTER_NOT_FOUND));

        if (voter.getStatus().equals(VoterStatus.VOTED)) {
            log.warn("Rejected voter validation because voterId={} already voted", voter.getId());
            throw new ValidationException(BackendErrorCodes.VOTER_ALREADY_VOTED);
        }

        Election election = voter.getElection();

        if (!election.getStatus().equals(ElectionStatus.ACTIVE)) {
            throw new ValidationException(BackendErrorCodes.ELECTION_CLOSED);
        }

        String sessionToken = java.util.UUID.randomUUID().toString();
        voter.setVotingToken(sessionToken);
        voter.setTokenExpiry(OffsetDateTime.now().plusMinutes(15));

        voterRepository.save(voter);
        List<QuestionResponseDto> questionDto = election.getQuestions().stream()
            .map(q -> new QuestionResponseDto(
                q.getId(), q.getText(), q.getType(), q.getMinChoices(), q.getMaxChoices(), q.getOptions().stream()
                .map(option -> new OptionResponseDto(option.getId(), option.getText()))
                .toList()))
            .toList();

        String language = "en";
        Long creatorId = election.getCreatorId();
        if (creatorId != null) {
            language = userRepository.findById(creatorId)
                .map(creator -> creator.getLanguage())
                .filter(lang -> lang != null && !lang.isBlank())
                .orElse("en");
        }

        log.info("Created voting session for voterId={} electionId={}", voter.getId(), election.getId());
        return new VoterValidationResponseDto(
            sessionToken,
            election.getId(),
            election.getTitle(),
            election.getDescription(),
            election.getStatus(),
            election.getStartAt(),
            election.getEndAt(),
            election.getPublicKey(),
            questionDto,
            language
        );
    }

    @Override
    @Transactional
    public void castBallot(VoterBallotDto toVote) throws ValidationException, ValidationListException {
        log.trace("castBallot(electionId={}, questions={})", toVote.electionId(), toVote.questions().size());

        final BigInteger valP = CryptoConstants.valP;
        final BigInteger bigIntElectionId = new BigInteger(String.valueOf(toVote.electionId()));

        if (toVote.voterToken() == null || toVote.voterToken().isBlank()) {
            log.warn("Rejected ballot for electionId={} because no voting token was provided", toVote.electionId());
            throw new ValidationException(BackendErrorCodes.INVALID_SESSION);
        }

        Voter voter = voterRepository.findByVotingToken(toVote.voterToken()).orElseThrow(() -> new ValidationException(BackendErrorCodes.INVALID_TOKEN));
        if (voter.getTokenExpiry() == null || voter.getTokenExpiry().isBefore(OffsetDateTime.now())) {
            voter.setVotingToken(null);
            voter.setTokenExpiry(null);
            voterRepository.save(voter);
            log.warn("Rejected ballot for electionId={} because voting session expired", toVote.electionId());
            throw new ValidationException(BackendErrorCodes.SESSION_EXPIRED);
        }

        if (!voter.getStatus().equals(VoterStatus.INVITED)) {
            log.warn("Rejected ballot for electionId={} with voter status={}", toVote.electionId(), voter.getStatus());
            throw new ValidationException(BackendErrorCodes.ALREADY_VOTED);
        }

        Election election = voter.getElection();

        if (!election.getStatus().equals(ElectionStatus.ACTIVE)) {
            throw new ValidationException(BackendErrorCodes.ELECTION_CLOSED);
        }

        List<QuestionBallotDto> questions = toVote.questions();
        List<Question> electionQuestions = election.getQuestions();

        Set<Long> dtoIds = new HashSet<>();
        for (QuestionBallotDto questionDto : questions) {
            if (!dtoIds.add(questionDto.questionId())) {
                throw new ValidationException(BackendErrorCodes.DUPLICATE_OPTION_ID);
            }
        }

        Set<Long> electionIds = new HashSet<>();
        for (Question q : electionQuestions) {
            electionIds.add(q.getId());
        }

        if (dtoIds.size() != electionIds.size() || !electionIds.containsAll(dtoIds)) {
            throw new ValidationException(BackendErrorCodes.QUESTIONS_MISMATCH);
        }


        BigInteger h = new BigInteger(election.getPublicKey());

        ArrayList<String> errors = new ArrayList<>();



        EncryptedBallotEntity ballotEntity = new EncryptedBallotEntity();
        ballotEntity.setElection(election);

        List<EncryptedVoteEntity> voteList = new ArrayList<>();

        for (QuestionBallotDto question : toVote.questions()) {
            BigInteger computedX = BigInteger.ONE;
            BigInteger computedY = BigInteger.ONE;
            for (OptionBallotDto option : question.options()) {
                if (!zkpVerificationService.verifyGeneralizedDisjunctiveZkp(bigIntElectionId, option.x(), option.y(), option.disjunctiveZkp(), h, 0, 1)) {
                    errors.add(BackendErrorCodes.ZKP_DISJUNCTIVE_FAILED);
                }

                BigInteger optX = new BigInteger(option.x());
                BigInteger optY = new BigInteger(option.y());

                if (optX.signum() <= 0 || optY.signum() <= 0) {
                    errors.add(BackendErrorCodes.INVALID_CIPHERTEXT);
                    continue;
                }

                computedX = computedX.multiply(optX.mod(valP)).mod(valP);
                computedY = computedY.multiply(optY.mod(valP)).mod(valP);
            }

            if (Objects.equals(question.questionType(), "SINGLE_CHOICE")) {
                BigInteger overallX = new BigInteger(question.overallZkp().x());
                BigInteger overallY = new BigInteger(question.overallZkp().y());

                if (overallX.signum() <= 0 || overallY.signum() <= 0) {
                    errors.add(BackendErrorCodes.OVERALL_CIPHERTEXT_INVALID);
                } else if (!computedX.equals(overallX) || !computedY.equals(overallY)) {
                    errors.add(BackendErrorCodes.OVERALL_ZKP_MISMATCH);
                }

                //for single choice its 1L
                if (!zkpVerificationService.verifyOverallZkp(bigIntElectionId, question.overallZkp(), h, 1L)) {
                    errors.add(BackendErrorCodes.OVERALL_ZKP_FAILED);
                }
            } else if (Objects.equals(question.questionType(), "MULTIPLE_CHOICE")) {
                if (!zkpVerificationService.verifyOverallProofEmptyBallot(bigIntElectionId, question.blankProof(), question.overallZkp(), h, question.questionMin(), question.questionMax())) {
                    errors.add(BackendErrorCodes.ZKP_DISJUNCTIVE_FAILED);
                }
                if (!zkpVerificationService.verifyBlankProof(bigIntElectionId, question.blankProof(), h)) {
                    errors.add(BackendErrorCodes.BLANK_PROOF_FAILED);
                }
            }


            for (OptionBallotDto option : question.options()) {
                EncryptedVoteEntity vote = new EncryptedVoteEntity();
                vote.setBallot(ballotEntity);
                vote.setOption(optionRepository.getReferenceById(option.optionId()));
                vote.setCiphertextX(option.x());
                vote.setCiphertextY(option.y());
                voteList.add(vote);
            }
        }

        if (!errors.isEmpty()) {
            log.warn("Rejected ballot for electionId={} with {} validation errors", election.getId(), errors.size());
            throw new ValidationListException(BackendErrorCodes.CAST_VOTE_FAILED, errors);
        }

        ballotEntity.setVotes(voteList);
        ballotEntity.setVoterToken(toVote.voterToken());

        voter.setStatus(VoterStatus.VOTED);
        voter.setVotingToken(null);
        voter.setTokenExpiry(null);
        voterRepository.save(voter);

        encryptedBallotEntityRepository.save(ballotEntity);
        log.info("Stored ballot for electionId={} votes={}", election.getId(), voteList.size());
    }
}

