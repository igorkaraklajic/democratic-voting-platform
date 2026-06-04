package at.ac.tuwien.sepr.groupphase.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Dto used to decrypt election in order to get results.
 *
 * @param creatorId electionId of the user that has created the corresponding election
 * @param electionId if of the election to decrypt
 * @param secretKey the secret key of the election
 */
public record ElectionDecryptDto(
    @NotNull
    @Positive
    Long creatorId,
    @NotNull
    @Positive
    Long electionId,
    @NotBlank
    @Size(max = 131072, message = "Secret key must not exceed 131072 characters")
    String secretKey
) {
}
