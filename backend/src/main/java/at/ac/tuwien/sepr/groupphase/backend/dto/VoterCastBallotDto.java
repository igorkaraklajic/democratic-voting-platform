package at.ac.tuwien.sepr.groupphase.backend.dto;

import electionguard.ballot.PlaintextBallot;

public record VoterCastBallotDto(
    String votingToken,
    PlaintextBallot plaintextBallot
) {
}
