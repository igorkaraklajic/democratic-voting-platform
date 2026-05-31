package at.ac.tuwien.sepr.groupphase.backend.dto.response;

/**
 * For returning an option.
 *
 * @param id id of the option
 * @param text option text
 */
public record OptionResponseDto(
    Long id,
    String text
) {}
