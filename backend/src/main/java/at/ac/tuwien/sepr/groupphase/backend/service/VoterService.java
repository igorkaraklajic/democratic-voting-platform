package at.ac.tuwien.sepr.groupphase.backend.service;

import at.ac.tuwien.sepr.groupphase.backend.dto.VoterCreateDTO;
import at.ac.tuwien.sepr.groupphase.backend.dto.VoterResponseDTO;

public interface VoterService {

    /**
     * Returns Voter with corresponding fingerprint
     *
     * @param fingerprint the hash of the public key for the corresponding voter
     * @return a DTO with all the necessary information for the voter
     */
    VoterResponseDTO getVoterByFingerprint(String fingerprint);

    /**
     * Creates a voter
     *
     * @param toCreate the content of the voter
     * @return the successfully created voter
     */
    VoterResponseDTO createVoter(VoterCreateDTO toCreate);
}
