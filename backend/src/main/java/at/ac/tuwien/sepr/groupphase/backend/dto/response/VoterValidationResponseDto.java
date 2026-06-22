package at.ac.tuwien.sepr.groupphase.backend.dto.response;

import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import jakarta.validation.constraints.NotBlank;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Will be returned after validating voter.
 *
 * @param voterToken To authenticate the voter in subsequent requests
 * @param id electionId of the election
 * @param title title of election
 * @param description corresponding description
 * @param electionStatus status of the election
 * @param startAt time at which election has to start
 * @param endAt time at which election should stop
 * @param publicKey The ElGamal public key used by the frontend to encrypt choices
 * @param questions questions of the elections
 * @param language the election's language ("en", "de", "zh") so the voter UI can match it
 */
public record VoterValidationResponseDto(
    String voterToken,
    Long id,
    String title,
    String description,
    ElectionStatus electionStatus,
    OffsetDateTime startAt,
    OffsetDateTime endAt,
    @NotBlank(message = "Election public key must be provided for encryption")
    String publicKey,
    List<QuestionResponseDto> questions,
    String language
) {
}
