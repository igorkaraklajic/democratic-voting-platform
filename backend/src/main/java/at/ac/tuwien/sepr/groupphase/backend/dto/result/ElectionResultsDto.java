package at.ac.tuwien.sepr.groupphase.backend.dto.result;

import at.ac.tuwien.sepr.groupphase.backend.dto.create.QuestionCreateDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Result of election.
 *
 * @param electionId electionId of the election
 * @param questions results of each question in election
 */
public record ElectionResultsDto(
    String electionId,
    String title,
    String description,
    OffsetDateTime startAt,
    OffsetDateTime endAt,
    List<QuestionResultDto> questions
) {}

