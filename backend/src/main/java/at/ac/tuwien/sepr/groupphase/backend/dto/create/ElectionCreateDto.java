package at.ac.tuwien.sepr.groupphase.backend.dto.create;

import at.ac.tuwien.sepr.groupphase.backend.exception.BackendErrorCodes;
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
    @NotBlank(message = BackendErrorCodes.TITLE_EMPTY)
    @Size(max = 255, message = BackendErrorCodes.TITLE_TOO_LONG)
    @NoHtml(message = BackendErrorCodes.TITLE_HTML)
    String title,
    @Size(max = 1023, message = BackendErrorCodes.DESCRIPTION_TOO_LONG)
    @NoHtml(message = BackendErrorCodes.DESCRIPTION_HTML)
    String description,
    @NotNull(message = BackendErrorCodes.START_AT_REQUIRED)
    @FutureOrPresent(message = BackendErrorCodes.START_AT_IN_PAST)
    OffsetDateTime startAt,
    @NotNull(message = BackendErrorCodes.END_AT_REQUIRED)
    @Future(message = BackendErrorCodes.END_AT_IN_PAST)
    OffsetDateTime endAt,
    @Valid
    @NotEmpty(message = BackendErrorCodes.QUESTIONS_EMPTY)
    List<QuestionCreateDto> questions,
    @Valid
    @NotEmpty(message = BackendErrorCodes.VOTERS_EMPTY)
    List<VoterCreateDto> voters,
    @Size(max = 4096, message = BackendErrorCodes.CUSTOM_MAIL_TOO_LONG)
    @NoHtml(message = BackendErrorCodes.CUSTOM_MAIL_HTML)
    String customMail,
    @NotEmpty(message = BackendErrorCodes.PUBLIC_KEY_EMPTY)
    String publicKey,
    @Valid
    List<TransferCreateDto> transfers
) {
}
