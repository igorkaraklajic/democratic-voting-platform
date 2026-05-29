package at.ac.tuwien.sepr.groupphase.backend.dto.result;

import at.ac.tuwien.sepr.groupphase.backend.dto.create.OptionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.QuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * To receiving the results for a question.
 *
 * @param questionId if of the question
 * @param options results for each option
 */
public record QuestionResultDto(
    String questionId,
    String text,
    QuestionType type,
    int minChoices,
    int maxChoices,
    List<OptionResultDto> options
) {}
