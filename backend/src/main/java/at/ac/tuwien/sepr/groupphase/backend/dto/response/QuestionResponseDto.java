package at.ac.tuwien.sepr.groupphase.backend.dto.response;

import at.ac.tuwien.sepr.groupphase.backend.entity.QuestionType;
import java.util.List;

/**
 * For returning a question.
 *
 * @param id electionId of the question
 * @param text the question text
 * @param type the question type
 * @param minChoices minimal amount of choices for a valid ballot
 * @param maxChoices maximal amount of choices for a valid ballot
 * @param options the options to choose from
 */
public record QuestionResponseDto(
    Long id,
    String text,
    QuestionType type,
    int minChoices,
    int maxChoices,
    List<OptionResponseDto> options
) {}
