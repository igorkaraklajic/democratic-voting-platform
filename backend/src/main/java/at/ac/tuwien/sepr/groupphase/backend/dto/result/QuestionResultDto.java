package at.ac.tuwien.sepr.groupphase.backend.dto.result;

import java.util.List;

/**
 * To receiving the results for a question.
 *
 * @param questionId if of the question
 * @param options results for each option
 */
public record QuestionResultDto(
    String questionId,
    List<OptionResultDto> options
) {}
