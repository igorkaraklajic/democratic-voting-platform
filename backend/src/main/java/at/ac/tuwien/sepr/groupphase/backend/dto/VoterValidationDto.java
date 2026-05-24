package at.ac.tuwien.sepr.groupphase.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

//before a voter votes his fingerprint is validated
public record VoterValidationDto(
    @NotBlank(message = "Fingerprint must not be blank")
    @Size(min = 64, max = 64, message = "Fingerprint must be exactly 64 characters long")
    @Pattern(regexp = "^[A-Fa-f0-9]{64}$", message = "Fingerprint must be a hexadecimal SHA-256 hash")
    String fingerprint
) {
}
