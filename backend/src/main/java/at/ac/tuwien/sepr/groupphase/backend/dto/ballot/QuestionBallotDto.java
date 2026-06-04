package at.ac.tuwien.sepr.groupphase.backend.dto.ballot;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

/**
 * Represents a question on the Ballot.
 *
 * @param questionId id of the question
 * @param options list of options and if they have been ticked or not
 */
public record QuestionBallotDto(
    @NotNull
    @Positive
    Long questionId,
    @Valid
    @NotEmpty
    List<OptionBallotDto> options
) {
}
