package at.ac.tuwien.sepr.groupphase.backend.dto;

import electionguard.ballot.DecryptedTallyOrBallot;

public record ElectionTallyResultsDto(
    DecryptedTallyOrBallot decryptedTallyOrBallot
) {
}
