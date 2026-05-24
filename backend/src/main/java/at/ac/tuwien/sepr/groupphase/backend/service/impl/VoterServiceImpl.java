package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.dto.VoterCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.VoterValidationResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.QuestionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.VoterCastBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionContextDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.OptionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.ElectionGuardService;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.EncryptedBallotEntity;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.repository.EncryptedBallotEntityRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.VoterRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.VoterService;
import electionguard.ballot.EncryptedBallot;
import jakarta.validation.ValidationException;
import kotlin.Pair;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class VoterServiceImpl implements VoterService {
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

        List<QuestionCreateDto> questionDto = election.getQuestions().stream()
                                                       .map(q -> new QuestionCreateDto(q.getText(), q.getType(), q.getMinChoices(), q.getMaxChoices(), q.getOptions().stream().map(option -> new OptionCreateDto(option.getText())).toList()))
                                                       .toList();

        List<VoterCreateDto> voterDto = election.getVoters().stream()
            .map(v -> new VoterCreateDto(v.getEmail()))
            .toList();

        ElectionContextDto electionDto = new ElectionContextDto(
            election.getId(),
            election.getCreatorId(),
            election.getTitle(),
            election.getDescription(),
            election.getStatus(),
            election.getStartAt(),
            election.getEndAt(),
            questionDto,
            voterDto,
            election.getCustomMail()
        );

        return new VoterValidationResponseDto(sessionToken, electionDto);
    }

    @Override
    @Transactional
    public String castBallot(VoterCastBallotDto toVote) throws ValidationException {
        Voter voter = voterRepository.findByVotingToken(toVote.votingToken()).orElseThrow(() -> new ValidationException("Invalid or expired voting token"));
        if (voter.getStatus().equals(VoterStatus.VOTED)) {
            throw new ValidationException("Vote has already been cast.");
        }
        Election election = voter.getElection();
        Pair<EncryptedBallot, String> pair = electionGuardService.encrypt(election.getContainer(), toVote.plaintextBallot());
        voter.setStatus(VoterStatus.VOTED);
        voter.setVotingToken(null);
        voter.setTokenExpiry(null);
        String copyTrackingBallotForCheckstyle = pair.getSecond();
        EncryptedBallotEntity encryptedBallotEntity = new EncryptedBallotEntity(pair.getFirst(), election);
        encryptedBallotEntityRepository.save(encryptedBallotEntity);
        return copyTrackingBallotForCheckstyle;
    }
}
