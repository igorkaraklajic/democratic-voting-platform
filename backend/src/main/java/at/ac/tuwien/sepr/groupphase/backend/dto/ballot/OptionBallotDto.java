package at.ac.tuwien.sepr.groupphase.backend.dto.ballot;

/**
 * Represents a tick (or non-tick) on the voter ballot.
 *
 * @param optionId the id of the option
 * @param picked true = voter picked this option, false = voter did not pick the option
 */
public record OptionBallotDto(
    Long optionId,
    boolean picked
) {
}
