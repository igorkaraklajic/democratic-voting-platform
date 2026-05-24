package at.ac.tuwien.sepr.groupphase.backend.dto;

/**
 * For voting.
 *
 * @param votingToken To authenticate the voter
 * @param plaintextBallot The ballot of the voter
 */
public record VoterBallotDto(
    String votingToken,
    PlaintextBallotDto plaintextBallot
) {
}
