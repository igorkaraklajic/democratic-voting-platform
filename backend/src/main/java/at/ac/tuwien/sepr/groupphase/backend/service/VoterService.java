package at.ac.tuwien.sepr.groupphase.backend.service;

import at.ac.tuwien.sepr.groupphase.backend.dto.VoterCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.VoterResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.VoterValidationResponseDto;

public interface VoterService {

    /**
     * Returns Voter with corresponding fingerprint.
     *
     * @param fingerprint the hash of the public key for the corresponding voter
     * @return a DTO with all the necessary information for the voter
     */
    VoterValidationResponseDto validateVoterFingerprint(String fingerprint);

    /**
     * Creates a voter.
     *
     * @param toCreate the content of the voter
     * @return the successfully created voter
     */
    VoterResponseDto createVoter(VoterCreateDto toCreate);
}
