package at.ac.tuwien.sepr.groupphase.backend.dto.result;

/**
 * To receiving the results for an option.
 *
 * @param optionId id of the option
 * @param text text of the option
 * @param cypherX the aggregated votes for x
 * @param cypherY the aggregated votes for y
 */
public record OptionEncryptedResultDto(
    Long optionId,
    String text,
    String cypherX,
    String cypherY
) {}
