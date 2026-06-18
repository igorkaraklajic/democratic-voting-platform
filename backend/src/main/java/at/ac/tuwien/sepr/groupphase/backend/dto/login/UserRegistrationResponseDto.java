package at.ac.tuwien.sepr.groupphase.backend.dto.login;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * the response dto when an account was registered.
 *
 * @param id the unique id of the creator
 * @param email email of the newly created account
 * @param userName username of the newly created account
 */

public record UserRegistrationResponseDto(
    Long id,

    @NotBlank(message = "Email must not be blank")
    @Email
    @Size(max = 254, message = "Email must not exceed 254 characters")
    String email,

    @NotBlank(message = "Field for username is empty")
    @Size(max = 20, message = "username must not exceed 64 characters")
    String userName
) {
}