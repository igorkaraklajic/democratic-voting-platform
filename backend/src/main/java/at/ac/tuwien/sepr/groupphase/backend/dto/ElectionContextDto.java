package at.ac.tuwien.sepr.groupphase.backend.dto;

import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.entity.Question;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.List;

public record ElectionContextDto(
    Long id,
    Long creatorId,
    String title,
    String description,
    ElectionStatus status,
    OffsetDateTime startAt,
    OffsetDateTime endAt,
    List<QuestionCreateDto> questions,
    List<VoterCreateDto> voters,
    String customMail
) {}
