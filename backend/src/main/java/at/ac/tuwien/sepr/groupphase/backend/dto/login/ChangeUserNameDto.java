package at.ac.tuwien.sepr.groupphase.backend.dto.login;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;


/**
 * Dto to change the userName.
 *
 * @param userName the newly chosen userName
 */
public record ChangeUserNameDto(
    @NotBlank(message = "Field for username is empty")
    @Size(max = 20, message = "username must not exceed 64 characters")
    String userName
) {
}
