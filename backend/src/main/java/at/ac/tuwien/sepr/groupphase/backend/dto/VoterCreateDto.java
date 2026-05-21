package at.ac.tuwien.sepr.groupphase.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VoterCreateDto(
    @NotNull
    Long electionId,
    @Email
    @NotBlank(message = "Voter must have an email")
    String email,
    @NotBlank(message = "Voter must have an appropriate fingerprint")
    @Size(min = 64, max = 64, message = "Fingerprint must be exactly 64 characters long")
    @Pattern(regexp = "^[A-Fa-f0-9]{64}$", message = "Fingerprint must be a hexadecimal SHA-256 hash")
    String voterFingerprint
) {
}
