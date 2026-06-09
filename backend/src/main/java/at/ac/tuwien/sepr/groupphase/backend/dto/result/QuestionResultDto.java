package at.ac.tuwien.sepr.groupphase.backend.dto.result;

import at.ac.tuwien.sepr.groupphase.backend.entity.QuestionType;

import java.util.List;

/**
 * To receiving the results for a question.
 *
 * @param questionId id of the question
 * @param options results for each option
 */
public record QuestionResultDto(
    Long questionId,
    String text,
    QuestionType type,
    int minChoices,
    int maxChoices,
    List<OptionEncryptedResultDto> options
) {}
