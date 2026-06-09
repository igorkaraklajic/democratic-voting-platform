package at.ac.tuwien.sepr.groupphase.backend.dto.response;

/**
 * To return after successfully creating an election.
 * It is the one time the secret key will be provided.
 *
 * @param electionId id of the election
 */
public record ElectionResponseDto(
    Long electionId
) {}
