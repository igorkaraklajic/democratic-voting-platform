package at.ac.tuwien.sepr.groupphase.backend.dto.create;

import at.ac.tuwien.sepr.groupphase.backend.validation.NoHtml;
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
 * @param title title of election
 * @param description corresponding description
 * @param startAt time at which election has to start
 * @param endAt time at which election should stop
 * @param questions questions of the elections
 * @param voters Voter list for election
 * @param customMail text that will be sent to all voters
 */
public record ElectionCreateDto(
    @NotBlank(message = "cannot be empty")
    @Size(max = 255, message = "must not exceed 255 characters")
    @NoHtml
    String title,
    @Size(max = 1023, message = "must not exceed 1023 characters")
    @NoHtml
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
    @Size(max = 4096, message = "must not exceed 4096 characters")
    @NoHtml
    String customMail,
    @NotEmpty
    String publicKey,
    @Valid
    List<TransferCreateDto> transfers
) {
}
