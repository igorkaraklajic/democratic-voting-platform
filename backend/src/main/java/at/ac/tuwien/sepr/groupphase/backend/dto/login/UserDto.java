package at.ac.tuwien.sepr.groupphase.backend.dto.login;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dto containing non sensible user data.
 *
 * @param email the users email
 * @param userName the newly chosen userName
 */
public record UserDto(
    @NotBlank(message = "Email must not be blank")
    @Email
    @Size(max = 254, message = "Email must not exceed 254 characters")
    String email,

    @NotBlank(message = "Field for username is empty")
    @Size(max = 20, message = "username must not exceed 64 characters")
    String userName
) {
}
