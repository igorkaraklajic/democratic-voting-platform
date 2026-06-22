package at.ac.tuwien.sepr.groupphase.backend.dto.create;

import at.ac.tuwien.sepr.groupphase.backend.exception.BackendErrorCodes;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * To create a voter.
 *
 * @param email email adress of the voter
 */
public record VoterCreateDto(
    @Email(message = BackendErrorCodes.VOTER_EMAIL_INVALID)
    @NotBlank(message = BackendErrorCodes.VOTER_EMAIL_EMPTY)
    @Size(max = 254, message = BackendErrorCodes.VOTER_EMAIL_TOO_LONG)
    String email
) {
}
