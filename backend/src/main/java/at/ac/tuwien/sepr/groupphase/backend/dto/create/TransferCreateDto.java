package at.ac.tuwien.sepr.groupphase.backend.dto.create;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record TransferCreateDto(
    @NotBlank
    @Email
    String from,
    @NotBlank
    @Email
    String to
) {
}
