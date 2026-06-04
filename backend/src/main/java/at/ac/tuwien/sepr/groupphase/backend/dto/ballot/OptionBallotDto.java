package at.ac.tuwien.sepr.groupphase.backend.dto.ballot;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Represents a tick (or non-tick) on the voter ballot.
 *
 * @param optionId the id of the option
 * @param picked For ranked questions: the rank (starting with 1 is most liked)
 *               For single and multiple choice: 1 is yes (ticked), 0 is no (not ticked)
 */
public record OptionBallotDto(
    @NotNull
    @Positive
    Long optionId,
    @Min(0)
    @Max(1)
    int picked
) {
}
