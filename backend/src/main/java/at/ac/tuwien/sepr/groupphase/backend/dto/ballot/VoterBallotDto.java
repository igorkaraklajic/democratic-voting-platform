package at.ac.tuwien.sepr.groupphase.backend.dto.ballot;

import java.util.List;

/**
 * For voting.
 *
 * @param voterToken To authenticate the voter
 * @param questions List of all the questions and what has been picked for each
 */
public record VoterBallotDto(
    String voterToken,
    Long electionId,
    List<QuestionBallotDto> questions
) {
}
