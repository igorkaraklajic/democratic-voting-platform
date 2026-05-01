package at.ac.tuwien.sepr.groupphase.backend.dto;

import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import java.time.LocalDateTime;
import java.util.List;

public record ElectionResponseDTO(
    Long id,
    String title,
    String description,
    ElectionStatus status,
    LocalDateTime startAt,
    LocalDateTime endAt,
    List<QuestionResponseDTO> questions
) {}
