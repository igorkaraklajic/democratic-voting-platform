package at.ac.tuwien.sepr.groupphase.backend.dto.login;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserChangePasswordDto(
    @NotBlank(message = "Email must not be blank")
    @Email
    @Size(max = 254, message = "Email must not exceed 254 characters")
    String email,

    @NotBlank(message = "Field for old Password is empty")
    @Size(max = 64, message = "Password must not exceed 64 characters")
    String oldPassword,

    @NotBlank(message = "Field for new Password is empty")
    @Size(max = 64, message = "Password must not exceed 64 characters")
    String newPassword
) {
}
