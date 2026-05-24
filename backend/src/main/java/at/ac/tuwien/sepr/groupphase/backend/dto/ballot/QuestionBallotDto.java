package at.ac.tuwien.sepr.groupphase.backend.dto.ballot;

import java.util.List;

/**
 * Represents a question on the Ballot.
 *
 * @param questionId id of the question
 * @param options list of options and if they have been ticked or not
 */
public record QuestionBallotDto(
    Long questionId,
    List<OptionBallotDto> options
) {
}
