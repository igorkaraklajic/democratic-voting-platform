package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.dto.QuestionResultDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.OptionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.PlaintextBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.QuestionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.VoterValidationResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.QuestionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.VoterBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.OptionCreateDto;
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
            questionDto
        );
    }

    @Override
    @Transactional
    public String castBallot(VoterBallotDto toVote) throws ValidationException {
        if (toVote.votingToken() == null || toVote.votingToken().isBlank()) {
            throw new ValidationException("Invalid session: No voting token provided.");
        }
        Voter voter = voterRepository.findByVotingToken(toVote.votingToken()).orElseThrow(() -> new ValidationException("Invalid or expired voting token"));
        if (voter.getTokenExpiry() == null || voter.getTokenExpiry().isBefore(OffsetDateTime.now())) {
            voter.setVotingToken(null);
            voter.setTokenExpiry(null);
            voterRepository.save(voter);
            throw new ValidationException("Your voting session has expired. Please reload the link from your email.");
        }

        if (voter.getStatus().equals(VoterStatus.VOTED)) {
            throw new ValidationException("Vote has already been cast.");
        }


        PlaintextBallotDto sourceBallot = toVote.plaintextBallot();
        if (sourceBallot == null) {
            throw new ValidationException("Ballot data is missing.");
        }

        java.util.List<electionguard.ballot.PlaintextBallot.Contest> egContests = new java.util.ArrayList<>();

        int contestOrder = 1;
        for (QuestionResponseDto questionDto : sourceBallot.questions()) {
            java.util.List<electionguard.ballot.PlaintextBallot.Selection> egSelections = new java.util.ArrayList<>();

            int selectionOrder = 1;
            for (OptionResponseDto optionDto : questionDto.options()) {
                //1 yes, 2 not selected
                int voteValue = 1;

                egSelections.add(new electionguard.ballot.PlaintextBallot.Selection(
                    optionDto.text(),
                    selectionOrder++,
                    voteValue
                ));
            }

            egContests.add(new electionguard.ballot.PlaintextBallot.Contest(
                questionDto.text(),
                contestOrder++,
                egSelections,
                java.util.Collections.emptyList()
            ));
        }

        voter.setStatus(VoterStatus.VOTED);
        voter.setVotingToken(null);
        voter.setTokenExpiry(null);
        voterRepository.save(voter);

        String ballotId = java.util.UUID.randomUUID().toString();
        String ballotStyleId = "default-style";

        electionguard.ballot.PlaintextBallot officialEgBallot = new electionguard.ballot.PlaintextBallot(
            ballotId, ballotStyleId, egContests, (Long) null, (String) null
        );

        Election election = voter.getElection();
        Pair<EncryptedBallot, String> pair = electionGuardService.encrypt(election.getContainer(), officialEgBallot);

        String copyTrackingBallotForCheckstyle = pair.getSecond();
        EncryptedBallotEntity encryptedBallotEntity = new EncryptedBallotEntity(pair.getFirst(), election);
        encryptedBallotEntityRepository.save(encryptedBallotEntity);
        return copyTrackingBallotForCheckstyle;
    }
}
