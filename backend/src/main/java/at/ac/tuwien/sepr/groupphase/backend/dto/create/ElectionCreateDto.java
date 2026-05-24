package at.ac.tuwien.sepr.groupphase.backend.dto.create;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Dto to create an election.
 *
 * @param creatorId electionId of user that wants to create election
 * @param title title of election
 * @param description corresponding description
 * @param startAt time at which election has to start
 * @param endAt time at which election should stop
 * @param questions questions of the elections
 * @param voters Voter list for election
 * @param customMail text that will be sent to all voters
 */
public record ElectionCreateDto(
    @NotNull
    Long creatorId,
    @NotBlank(message = "cannot be empty")
    String title,
    @Size(max = 1023)
    String description,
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
