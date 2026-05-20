package at.ac.tuwien.sepr.groupphase.backend.dto;

import at.ac.tuwien.sepr.groupphase.backend.entity.Question;

import java.util.List;

public record ElectionContextDto(
    Long id,
    Long creatorId,
    String title,
    String description,
    List<QuestionCreateDto> questions
) {}
