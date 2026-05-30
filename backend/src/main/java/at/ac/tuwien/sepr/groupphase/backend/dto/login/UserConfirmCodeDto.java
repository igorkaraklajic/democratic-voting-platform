package at.ac.tuwien.sepr.groupphase.backend.dto.login;

import jakarta.validation.constraints.NotBlank;

public record UserConfirmCodeDto(
    @NotBlank
    String code
) {
}
