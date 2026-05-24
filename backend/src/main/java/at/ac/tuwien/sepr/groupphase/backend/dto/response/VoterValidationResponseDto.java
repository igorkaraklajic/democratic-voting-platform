package at.ac.tuwien.sepr.groupphase.backend.dto.response;

import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Will be returned after validating voter.
 *
 * @param electionId electionId of the election
 * @param title title of election
 * @param description corresponding description
 * @param electionStatus status of the election
 * @param startAt time at which election has to start
 * @param endAt time at which election should stop
 * @param questions questions of the elections
 */
public record VoterValidationResponseDto(
    String voterToken,
    Long electionId,
    String title,
    String description,
    ElectionStatus electionStatus,
    OffsetDateTime startAt,
    OffsetDateTime endAt,
    List<QuestionResponseDto> questions
) {}
