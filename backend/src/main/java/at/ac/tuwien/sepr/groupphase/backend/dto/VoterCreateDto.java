package at.ac.tuwien.sepr.groupphase.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

//when election is created, the voters are saved/ created
public record VoterCreateDto(
    @Email
    @NotBlank(message = "Voter must have an email")
    String email
) {
}
