package at.ac.tuwien.sepr.groupphase.backend.dto;

import at.ac.tuwien.sepr.groupphase.backend.entity.QuestionType;

import java.util.List;

public record QuestionCreateDto(
    String text,
    QuestionType type,
    int minChoices,
    int maxChoices,
    List<OptionCreateDto> options
) {
}
