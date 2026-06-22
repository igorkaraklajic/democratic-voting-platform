package at.ac.tuwien.sepr.groupphase.backend.dto.create;

import at.ac.tuwien.sepr.groupphase.backend.entity.QuestionType;
import at.ac.tuwien.sepr.groupphase.backend.exception.BackendErrorCodes;
import at.ac.tuwien.sepr.groupphase.backend.validation.NoHtml;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * For creating a question.
 *
 * @param text Question
 * @param type the question type
 * @param minChoices minimal amount of choices for a valid ballot
 * @param maxChoices maximal amount of choices for a valid ballot
 * @param options the options to vote from
 */
public record QuestionCreateDto(
    @NotBlank(message = BackendErrorCodes.QUESTION_TEXT_EMPTY)
    @Size(max = 1023, message = BackendErrorCodes.QUESTION_TEXT_TOO_LONG)
    @NoHtml(message = BackendErrorCodes.QUESTION_TEXT_HTML)
    String text,
    @NotNull(message = BackendErrorCodes.QUESTION_TYPE_REQUIRED)
    QuestionType type,
    @Min(value = 1, message = BackendErrorCodes.QUESTION_MIN_CHOICES)
    int minChoices,
    @Min(value = 1, message = BackendErrorCodes.QUESTION_MAX_CHOICES)
    int maxChoices,
    @Valid
    @NotEmpty(message = BackendErrorCodes.OPTIONS_EMPTY)
    List<OptionCreateDto> options
) {
}
