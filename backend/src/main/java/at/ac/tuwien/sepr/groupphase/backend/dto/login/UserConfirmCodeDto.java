package at.ac.tuwien.sepr.groupphase.backend.dto.login;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UserConfirmCodeDto(
    @NotBlank
    @Pattern(regexp = "^\\d{6}$", message = "Code must be exactly 6 digits")
    String code
) {
}
