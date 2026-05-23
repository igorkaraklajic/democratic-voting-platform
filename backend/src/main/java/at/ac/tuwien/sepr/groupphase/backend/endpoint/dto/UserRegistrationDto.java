package at.ac.tuwien.sepr.groupphase.backend.endpoint.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserRegistrationDto(
    @NotBlank(message = "Email must not be blank")
    @Email
    @Size(max = 254, message = "Email must not exceed 254 characters")
    String email,

    @NotBlank(message = "Password must not be blank")
    @Size(max = 64, message = "Password must not exceed 64 characters")
    String password
) {
    @Override
    public String toString() {
        return "UserRegistrationDto{"
            + "email='" + email + '\''
            + ", password='<hidden>'"
            + '}';
    }
}