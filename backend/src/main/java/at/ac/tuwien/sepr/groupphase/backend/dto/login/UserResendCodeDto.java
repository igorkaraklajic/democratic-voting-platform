package at.ac.tuwien.sepr.groupphase.backend.dto.login;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;

/**
 * For resending the verification code to a user.
 */
public record UserResendCodeDto(
    @NotNull
    @Email
    String email
) {
}
