package at.ac.tuwien.sepr.groupphase.backend.dto;

import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;

public record VoterResponseDto(
    Long id,
    ElectionContextDto election,
    String email,
    VoterStatus status,
    String voterFingerprint
) {
}
