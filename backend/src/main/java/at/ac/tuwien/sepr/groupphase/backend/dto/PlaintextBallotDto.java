package at.ac.tuwien.sepr.groupphase.backend.dto;

import java.util.List;

public record PlaintextBallotDto(
    String ballotId,
    List<QuestionResponseDto> questions
) {}