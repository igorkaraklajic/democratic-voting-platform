package at.ac.tuwien.sepr.groupphase.backend.dto.create;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * To create a voter.
 *
 * @param email email adress of the voter
 */
public record VoterCreateDto(
    @Email
    @NotBlank(message = "Voter must have an email")
    @Size(max = 254, message = "Email must not exceed 254 characters")
    String email
) {
}
