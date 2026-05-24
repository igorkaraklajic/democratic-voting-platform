package at.ac.tuwien.sepr.groupphase.backend.dto;

import at.ac.tuwien.sepr.groupphase.backend.dto.response.QuestionResponseDto;

import java.util.List;

/**
 * For casting a ballot (voting).
 *
 * @param questions responses for each question
 */
public record PlaintextBallotDto(
    List<QuestionResponseDto> questions
) {}