package at.ac.tuwien.sepr.groupphase.backend.dto.create;

import at.ac.tuwien.sepr.groupphase.backend.exception.BackendErrorCodes;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record TransferCreateDto(
    @NotBlank(message = BackendErrorCodes.TRANSFER_FROM_EMPTY)
    @Email(message = BackendErrorCodes.TRANSFER_FROM_INVALID)
    String from,
    @NotBlank(message = BackendErrorCodes.TRANSFER_TO_EMPTY)
    @Email(message = BackendErrorCodes.TRANSFER_TO_INVALID)
    String to
) {
}
