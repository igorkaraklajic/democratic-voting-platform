package at.ac.tuwien.sepr.groupphase.backend.dto;

public record VoterValidationResponseDto(
    String voterToken,
    ElectionContextDto election
) {}
