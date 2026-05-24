package at.ac.tuwien.sepr.groupphase.backend.dto;

//voter votes
public record VoterBallotDto(
    String votingToken,
    PlaintextBallotDto plaintextBallot
) {
}
