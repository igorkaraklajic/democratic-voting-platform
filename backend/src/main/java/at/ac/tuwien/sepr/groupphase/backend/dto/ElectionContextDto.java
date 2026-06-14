package at.ac.tuwien.sepr.groupphase.backend.dto;

import at.ac.tuwien.sepr.groupphase.backend.dto.create.TransferCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.VoterCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.QuestionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Detailed view of an election.
 *
 * @param id electionId of the election
 * @param creatorId electionId of user that wants to create election
 * @param title title of election
 * @param description corresponding description
 * @param status Status of the election
 * @param startAt time at which election has to start
 * @param endAt time at which election should stop
 * @param questions questions of the elections
 * @param voters Voter list for election
 * @param voterTurnout current turnout as ballots divided by eligible voters, between 0.0 and 1.0
 * @param customMail text that will be sent to all voters
 * @param transfers configured vote transfers
 */
public record ElectionContextDto(
    Long id,
    Long creatorId,
    String title,
    String description,
    ElectionStatus status,
    OffsetDateTime startAt,
    OffsetDateTime endAt,
    List<QuestionResponseDto> questions,
    List<VoterCreateDto> voters,
    float voterTurnout,
    String customMail,
    List<TransferCreateDto> transfers
) {}
