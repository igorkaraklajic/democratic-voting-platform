package at.ac.tuwien.sepr.groupphase.backend.dto;

import at.ac.tuwien.sepr.groupphase.backend.entity.QuestionType;
import java.util.List;

public record QuestionResponseDTO(
    int id,
    String text,
    QuestionType type,
    int minChoices,
    int maxChoices,
    List<OptionResponseDTO> options
) {}
