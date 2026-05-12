package at.ac.tuwien.sepr.groupphase.backend.dto;

import  at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import electionguard.keyceremony.KeyCeremonyTrustee;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;

public record ElectionResponseDto(
    Long id,
    Long creatorId,
    String title,
    String description,
    ElectionStatus status,
    OffsetDateTime startAt,
    OffsetDateTime endAt,
    List<QuestionResponseDto> questions,
    KeyCeremonyTrustee secretKey
) {}
