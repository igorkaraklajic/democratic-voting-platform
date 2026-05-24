package at.ac.tuwien.sepr.groupphase.backend.dto;

import java.util.List;

public record ElectionResultsDto(
    String id,
    List<QuestionResultDto> questions
) {}

