package at.ac.tuwien.sepr.groupphase.backend.dto;

import at.ac.tuwien.sepr.groupphase.backend.entity.QuestionType;
import java.util.List;

public record QuestionResponseDto(
    int id,
    String text,
    QuestionType type,
    int minChoices,
    int maxChoices,
    List<OptionResponseDto> options
) {}
