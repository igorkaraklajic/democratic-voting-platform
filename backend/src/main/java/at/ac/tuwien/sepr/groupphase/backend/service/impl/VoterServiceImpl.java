package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.config.CryptoConstants;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.DisjunctiveZkpDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.OptionBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.QuestionBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.VoterBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.OptionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.QuestionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.VoterValidationResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.EncryptedBallotEntity;
import at.ac.tuwien.sepr.groupphase.backend.entity.EncryptedVoteEntity;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import at.ac.tuwien.sepr.groupphase.backend.repository.EncryptedBallotEntityRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.OptionRepository;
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
import java.util.List;
import java.util.Objects;

@Service
public class VoterServiceImpl implements VoterService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Logger log = LoggerFactory.getLogger(VoterServiceImpl.class);
    private final VoterRepository voterRepository;
    private final ZkpVerificationService zkpVerificationService;
    private final OptionRepository optionRepository;

    private final EncryptedBallotEntityRepository encryptedBallotEntityRepository;

    public VoterServiceImpl(
        VoterRepository voterRepository,
        EncryptedBallotEntityRepository encryptedBallotEntityRepository,
        ZkpVerificationService zkpVerificationService,
        OptionRepository optionRepository) {
        this.optionRepository = optionRepository;
        this.voterRepository = voterRepository;
        this.zkpVerificationService = zkpVerificationService;
        this.encryptedBallotEntityRepository = encryptedBallotEntityRepository;
    }

    @Override
    @Transactional
    public VoterValidationResponseDto validateVoterFingerprint(String fingerprint) {
        log.trace("validateVoterFingerprint(fingerprintPresent={})", fingerprint != null && !fingerprint.isBlank());

        Voter voter = voterRepository.findByVoterFingerprint(fingerprint)
            .orElseThrow(() -> new ValidationException("Voter not found"));

        if (voter.getStatus().equals(VoterStatus.VOTED)) {
            log.warn("Rejected voter validation because voterId={} already voted", voter.getId());
            throw new ValidationException("Voter has already voted for this election");
        }

        String sessionToken = java.util.UUID.randomUUID().toString();
        voter.setVotingToken(sessionToken);
        voter.setTokenExpiry(OffsetDateTime.now().plusMinutes(15));

        voterRepository.save(voter);
        Election election = voter.getElection();
        List<QuestionResponseDto> questionDto = election.getQuestions().stream()
            .map(q -> new QuestionResponseDto(
                q.getId(), q.getText(), q.getType(), q.getMinChoices(), q.getMaxChoices(), q.getOptions().stream()
                .map(option -> new OptionResponseDto(option.getId(), option.getText()))
                .toList()))
            .toList();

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
            questionDto
        );
    }

    @Override
    @Transactional
    public void castBallot(VoterBallotDto toVote) throws ValidationException, ValidationListException {
        log.trace("castBallot(electionId={}, questions={})", toVote.electionId(), toVote.questions().size());

        final BigInteger valP = CryptoConstants.valP;
        final BigInteger bigIntElectionId = new BigInteger(String.valueOf(toVote.electionId()));
        //TODO Validate that each question and option in the tovote entity references the election that it should reference according to the voter token

        if (toVote.voterToken() == null || toVote.voterToken().isBlank()) {
            log.warn("Rejected ballot for electionId={} because no voting token was provided", toVote.electionId());
            throw new ValidationException("Invalid session: No voting token provided.");
        }

        Voter voter = voterRepository.findByVotingToken(toVote.voterToken()).orElseThrow(() -> new ValidationException("Invalid or expired voting token"));
        if (voter.getTokenExpiry() == null || voter.getTokenExpiry().isBefore(OffsetDateTime.now())) {
            voter.setVotingToken(null);
            voter.setTokenExpiry(null);
            voterRepository.save(voter);
            log.warn("Rejected ballot for voterId={} because voting session expired", voter.getId());
            throw new ValidationException("Your voting session has expired. Please reload the link from your email.");
        }

        if (!voter.getStatus().equals(VoterStatus.INVITED)) {
            log.warn("Rejected ballot for voterId={} with status={}", voter.getId(), voter.getStatus());
            throw new ValidationException("Vote has already been cast.");
        }

        Election election = voter.getElection();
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
                    errors.add("Disjunctive Zero Knowledge Proof could not be verified.");
                }

                BigInteger optX = new BigInteger(option.x());
                BigInteger optY = new BigInteger(option.y());

                if (optX.signum() <= 0 || optY.signum() <= 0) {
                    errors.add("Option ciphertext components must be positive.");
                    continue;
                }

                computedX = computedX.multiply(optX.mod(valP)).mod(valP);
                computedY = computedY.multiply(optY.mod(valP)).mod(valP);
            }

            if (Objects.equals(question.questionType(), "SINGLE_CHOICE")) {
                BigInteger overallX = new BigInteger(question.overallZkp().x());
                BigInteger overallY = new BigInteger(question.overallZkp().y());

                if (overallX.signum() <= 0 || overallY.signum() <= 0) {
                    errors.add("Overall ciphertext components must be positive.");
                } else if (!computedX.equals(overallX) || !computedY.equals(overallY)) {
                    errors.add("Overall Zero Knowledge Proof is not just all options multiplied");
                }

                //for single choice its 1L
                if (!zkpVerificationService.verifyOverallZkp(bigIntElectionId, question.overallZkp(), h, 1L)) {
                    errors.add("Overall Zero Knowledge Proof could not be verified.");
                }
            } else if (Objects.equals(question.questionType(), "MULTIPLE_CHOICE")) {
                DisjunctiveZkpDto disjunctiveZkpDto = new DisjunctiveZkpDto(question.overallZkp().paramA(), question.overallZkp().paramB());
                if (!zkpVerificationService.verifyGeneralizedDisjunctiveZkp(bigIntElectionId, computedX.toString(), computedY.toString(), disjunctiveZkpDto, h, question.questionMin(), question.questionMax())) {
                    errors.add("Disjunctive Zero Knowledge Proof could not be verified.");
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
            log.warn("Rejected ballot for voterId={} electionId={} with {} validation errors", voter.getId(), election.getId(), errors.size());
            throw new ValidationListException("Casting the Vote Failed", errors);
        }

        ballotEntity.setVotes(voteList);
        ballotEntity.setVoterToken(toVote.voterToken()); //TODO discuss in the team when and how the voter token should be sent

        voter.setStatus(VoterStatus.VOTED);
        voter.setVotingToken(null);
        voter.setTokenExpiry(null);
        voterRepository.save(voter);

        encryptedBallotEntityRepository.save(ballotEntity);
        log.info("Stored ballot for voterId={} electionId={} votes={}", voter.getId(), election.getId(), voteList.size());
    }
}

