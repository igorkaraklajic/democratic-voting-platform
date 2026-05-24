package at.ac.tuwien.sepr.groupphase.backend.dto;

import java.util.List;

public record QuestionResultDto(
    String questionId,
    List<OptionResultDto> options
) {}
