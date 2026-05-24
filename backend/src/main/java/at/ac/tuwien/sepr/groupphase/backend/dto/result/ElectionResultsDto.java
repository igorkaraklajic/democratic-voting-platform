package at.ac.tuwien.sepr.groupphase.backend.dto.result;

import java.util.List;

/**
 * Result of election.
 *
 * @param electionId electionId of the election
 * @param questions results of each question in election
 */
public record ElectionResultsDto(
    String electionId,
    List<QuestionResultDto> questions
) {}

