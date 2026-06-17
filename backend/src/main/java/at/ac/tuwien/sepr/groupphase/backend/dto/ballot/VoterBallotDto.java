package at.ac.tuwien.sepr.groupphase.backend.dto.ballot;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.math.BigInteger;
import java.util.List;

/**
 * For voting.
 *
 * @param voterToken To authenticate the voter
 * @param questions List of all the questions and what has been picked for each
 */
public record VoterBallotDto(
    @NotBlank
    @Pattern(regexp = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$", message = "Voting token must be a valid UUID")
    String voterToken,
    @NotNull
    @Positive
    Long electionId,
    @Valid
    @NotEmpty
    List<QuestionBallotDto> questions
) {
}
