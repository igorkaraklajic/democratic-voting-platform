package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.QuestionBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.OptionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.QuestionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.VoterValidationResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.VoterBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.ElectionGuardService;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.EncryptedBallotEntity;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.repository.EncryptedBallotEntityRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.VoterRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.VoterService;
import electionguard.ballot.EncryptedBallot;
import electionguard.ballot.PlaintextBallot;
import jakarta.validation.ValidationException;
import kotlin.Pair;
import java.security.SecureRandom;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
public class VoterServiceImpl implements VoterService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private final VoterRepository voterRepository;
    private final ElectionGuardService electionGuardService;

    private final EncryptedBallotEntityRepository encryptedBallotEntityRepository;

    public VoterServiceImpl(VoterRepository voterRepository, ElectionGuardService electionGuardService,  EncryptedBallotEntityRepository encryptedBallotEntityRepository) {
        this.voterRepository = voterRepository;
        this.electionGuardService = electionGuardService;
        this.encryptedBallotEntityRepository = encryptedBallotEntityRepository;
    }

    @Override
    @Transactional
    public VoterValidationResponseDto validateVoterFingerprint(String fingerprint) {
        Voter voter = voterRepository.findByVoterFingerprint(fingerprint)
            .orElseThrow(() -> new ValidationException("Voter not found"));

        if (voter.getStatus().equals(VoterStatus.VOTED)) {
            throw new ValidationException("Voter has already voted for this election");
        }

        String sessionToken = java.util.UUID.randomUUID().toString();
        voter.setVotingToken(sessionToken);
        voter.setTokenExpiry(OffsetDateTime.now().plusMinutes(15));

        voterRepository.save(voter);
        Election election = voter.getElection();

        List<QuestionResponseDto> questionDto = election.getQuestions().stream()
                                                       .map(q -> new QuestionResponseDto(
                                                           q.getId(), q.getText(), q.getType(), q.getMinChoices(), q.getMaxChoices(), q.getOptions().stream().map(option -> new OptionResponseDto(option.getId(), option.getText())).toList()))
                                                       .toList();

        return new VoterValidationResponseDto(
            sessionToken,
            election.getId(),
            election.getTitle(),
            election.getDescription(),
            election.getStatus(),
            election.getStartAt(),
            election.getEndAt(),
            "", /// todo add election.getPublicKey()
            questionDto
        );
    }

    @Override
    @Transactional
    public String castBallot(VoterBallotDto toVote) throws ValidationException {
        if (toVote.voterToken() == null || toVote.voterToken().isBlank()) {
            throw new ValidationException("Invalid session: No voting token provided.");
        }

        Voter voter = voterRepository.findByVotingToken(toVote.voterToken()).orElseThrow(() -> new ValidationException("Invalid or expired voting token"));
        if (voter.getTokenExpiry() == null || voter.getTokenExpiry().isBefore(OffsetDateTime.now())) {
            voter.setVotingToken(null);
            voter.setTokenExpiry(null);
            voterRepository.save(voter);
            throw new ValidationException("Your voting session has expired. Please reload the link from your email.");
        }

        if (voter.getStatus().equals(VoterStatus.VOTED)) {
            throw new ValidationException("Vote has already been cast.");
        }

        // Do not mark voter as voted until ballot is successfully encrypted and stored.
        Election election = voter.getElection();

        String ballotId = java.util.UUID.randomUUID().toString();
        String ballotStyleId = election.getContainer().component1().getBallotStyles().getFirst().getBallotStyleId();

        PlaintextBallot officialEgBallot = getPlaintextBallot(toVote, ballotId, ballotStyleId);
        Pair<EncryptedBallot, String> pair = electionGuardService.encrypt(election.getContainer(), officialEgBallot);

        EncryptedBallotEntity encryptedBallotEntity = new EncryptedBallotEntity(pair.getFirst(), election);
        encryptedBallotEntityRepository.save(encryptedBallotEntity);

        // Now mark the voter as having voted and overwrite the fingerprint so it cannot be reused.
        voter.setStatus(VoterStatus.VOTED);
        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);
        String randomFingerprint = java.util.HexFormat.of().formatHex(randomBytes);
        voter.setVoterFingerprint(randomFingerprint);
        voter.setVotingToken(null);
        voter.setTokenExpiry(null);
        voterRepository.save(voter);

        final String copyTrackingBallotForCheckstyle = pair.getSecond();
        return copyTrackingBallotForCheckstyle;
    }

    /// TODO update to use new DTOs
    private PlaintextBallot getPlaintextBallot(VoterBallotDto toVote, String ballotId, String ballotStyleId) {
        return new PlaintextBallot(
            ballotId,
            ballotStyleId,
            //same idea as the one in createManifest()
            //the id's must match the one's in the manifest
            IntStream.range(0, toVote.questions().size())
                     .mapToObj(questionIndex -> {
                         QuestionBallotDto questionBallotDto = toVote.questions().get(questionIndex);
                         List<PlaintextBallot.Selection> egSelections =
                             IntStream.range(0, questionBallotDto.options().size())
                                      .mapToObj(optionIndex -> new PlaintextBallot.Selection(
                                          "q" + (questionIndex + 1) + "-selection-" + (optionIndex + 1),
                                          optionIndex + 1,
                                          /// Todo Implement ElGamal decryption / ZKP verification here
                                          /// // For now, stubbed to fix compilation after crypto DTO update
                                          //questionBallotDto.options().get(optionIndex).picked()
                                          0
                                      ))
                                      .toList();
                         return new PlaintextBallot.Contest(
                             "question-" + (questionIndex + 1),
                             questionIndex + 1,
                             egSelections,
                             Collections.emptyList()
                         );
                     })
                     .toList(),
            null,
            null
        );
    }
}

