package at.ac.tuwien.sepr.groupphase.backend.service;

import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.VoterBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.VoterValidationResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;

public interface VoterService {

    /**
     * Returns Voter with corresponding fingerprint.
     *
     * @param fingerprint the hash of the public key for the corresponding voter
     * @return a DTO with all the necessary information for the voter
     */
    VoterValidationResponseDto validateVoterFingerprint(String fingerprint);

    /**
     * Casts a ballot for a voter.
     *
     * @param toVote the ballot to be cast
     */
    void castBallot(VoterBallotDto toVote) throws ValidationListException;
}
