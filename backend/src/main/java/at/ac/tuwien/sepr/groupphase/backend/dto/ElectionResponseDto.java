package at.ac.tuwien.sepr.groupphase.backend.dto;

import  at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import electionguard.keyceremony.KeyCeremonyTrustee;

import java.time.LocalDateTime;
import java.util.List;

public record ElectionResponseDto(
    Long id,
    Long creatorId,
    String title,
    String description,
    ElectionStatus status,
    LocalDateTime startAt,
    LocalDateTime endAt,
    List<QuestionResponseDto> questions,
    List<VoterResponseDto> voters,
    String customMail,
    KeyCeremonyTrustee secretKey
) {}
