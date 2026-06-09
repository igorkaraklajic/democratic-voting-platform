package at.ac.tuwien.sepr.groupphase.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Dto used to decrypt election in order to get results.
 *
 * @param electionId if of the election to decrypt
 */
public record ElectionResultsRequestDto(
    @NotNull
    @Positive
    Long electionId
) {
}
