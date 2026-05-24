package at.ac.tuwien.sepr.groupphase.backend.dto.create;

import jakarta.validation.constraints.NotBlank;

/**
 * To create the option of a question.
 *
 * @param text name of the option
 */
public record OptionCreateDto(
    @NotBlank
    String text
) {
}
