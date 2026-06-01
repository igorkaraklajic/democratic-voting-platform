package at.ac.tuwien.sepr.groupphase.backend.dto.result;

/**
 * To receiving the results for an option.
 *
 * @param optionId id of the option
 * @param numOfVotes number of votes that this option received
 */
public record OptionResultDto(
    Long optionId,
    String text,
    int numOfVotes
) {}
