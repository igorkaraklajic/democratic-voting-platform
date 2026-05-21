package at.ac.tuwien.sepr.groupphase.backend.dto;

import at.ac.tuwien.sepr.groupphase.backend.ElectionContainer;
import  at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import electionguard.keyceremony.KeyCeremonyTrustee;
import electionguard.tally.AccumulateTally;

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
    List<VoterResponseDto> voters,
    String customMail,
    ElectionContainer container,
    AccumulateTally tally,
    KeyCeremonyTrustee secretKey
) {}
