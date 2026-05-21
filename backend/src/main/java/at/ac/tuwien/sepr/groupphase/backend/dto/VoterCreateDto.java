package at.ac.tuwien.sepr.groupphase.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;


public record VoterCreateDto(
    @Email
    @NotBlank(message = "Voter must have an email")
    String email
) {
}
