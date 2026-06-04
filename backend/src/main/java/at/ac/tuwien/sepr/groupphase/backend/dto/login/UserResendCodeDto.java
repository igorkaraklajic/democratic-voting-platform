package at.ac.tuwien.sepr.groupphase.backend.dto.login;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * For resending the verification code to a user.
 */
public record UserResendCodeDto(
    @NotBlank(message = "Email must not be blank")
    @Email
    @Size(max = 254, message = "Email must not exceed 254 characters")
    String email
) {
}
