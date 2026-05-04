package at.ac.tuwien.sepr.groupphase.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record VoterCreateDTO(
    @NotNull
    Long electionId,
    @Email
    @NotBlank(message = "Voter must have an email")
    String email,
    @NotBlank(message = "Voter must have an appropriate fingerprint")
    String voterFingerprint
) {
}
