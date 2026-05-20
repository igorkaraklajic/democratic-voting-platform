package at.ac.tuwien.sepr.groupphase.backend.dto;

import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;

public record ElectionCreateDto(
    @NotNull
    Long creatorId,
    @NotBlank(message = "cannot be empty")
    String title,
    @Size(max = 1023)
    String description,
    ElectionStatus status,
    @NotNull
    @FutureOrPresent
    OffsetDateTime startAt,
    @NotNull
    @Future
    OffsetDateTime endAt,
    @Valid
    @NotEmpty
    List<QuestionCreateDto> questions,
    @Valid
    @NotEmpty
    List<VoterCreateDto> voters,
    String customMail

) {
}
