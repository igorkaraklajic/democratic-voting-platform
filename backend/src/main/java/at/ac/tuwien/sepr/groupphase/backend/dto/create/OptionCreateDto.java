package at.ac.tuwien.sepr.groupphase.backend.dto.create;

import at.ac.tuwien.sepr.groupphase.backend.exception.BackendErrorCodes;
import at.ac.tuwien.sepr.groupphase.backend.validation.NoHtml;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * To create the option of a question.
 *
 * @param text name of the option
 */
public record OptionCreateDto(
    @NotBlank(message = BackendErrorCodes.OPTION_TEXT_EMPTY)
    @Size(max = 255, message = BackendErrorCodes.OPTION_TEXT_TOO_LONG)
    @NoHtml(message = BackendErrorCodes.OPTION_TEXT_HTML)
    String text
) {
}
