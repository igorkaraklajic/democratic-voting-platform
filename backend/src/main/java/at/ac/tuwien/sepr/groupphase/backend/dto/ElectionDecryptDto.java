package at.ac.tuwien.sepr.groupphase.backend.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Dto used to decrypt election in order to get results.
 *
 * @param creatorId electionId of the user that has created the corresponding election
 * @param electionId if of the election to decrypt
 * @param secretKey the secret key of the election
 */
public record ElectionDecryptDto(
    @NotNull
    Long creatorId,
    @NotNull
    Long electionId,
    @NotNull
    String secretKey
) {
}
