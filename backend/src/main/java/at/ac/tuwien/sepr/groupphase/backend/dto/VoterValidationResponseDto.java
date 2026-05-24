package at.ac.tuwien.sepr.groupphase.backend.dto;

import java.time.OffsetDateTime;
import java.util.List;

//when voter is validated the election returns
public record VoterValidationResponseDto(
    String voterToken,
    Long id,
    String title,
    String description,
    OffsetDateTime startAt,
    OffsetDateTime endAt,
    List<QuestionCreateDto> questions
) {}
