package at.ac.tuwien.sepr.groupphase.backend.dto.create;

import at.ac.tuwien.sepr.groupphase.backend.entity.QuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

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
    @NotBlank
    String text,
    @NotNull
    QuestionType type,
    @Min(1)
    int minChoices,
    @Min(1)
    int maxChoices,
    @Valid
    @NotEmpty
    List<OptionCreateDto> options
) {
}
