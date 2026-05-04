package at.ac.tuwien.sepr.groupphase.backend.dto;

import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;

public record VoterResponseDTO(
    Long id,
    Long electionId,
    String email,
    VoterStatus status,
    String voterFingerprint
) {
}
