package at.ac.tuwien.sepr.groupphase.backend.dto.login;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dto to register an accoount.
 *
 * @param email the users email
 * @param userName the chosen username
 * @param password the chosen password
 */
public record UserRegistrationDto(
    @NotBlank(message = "Email must not be blank")
    @Email
    @Size(max = 254, message = "Email must not exceed 254 characters")
    String email,

    @NotBlank(message = "Field for username is empty")
    @Size(max = 64, message = "username must not exceed 64 characters")
    String userName,

    @NotBlank(message = "Password must not be blank")
    @Size(max = 64, message = "Password must not exceed 64 characters")
    String password
) {
}