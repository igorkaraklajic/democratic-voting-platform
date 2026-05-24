package at.ac.tuwien.sepr.groupphase.backend.dto;

import java.util.List;

public record ContestDto(
    String contestId,
    List<SelectionDto> selections
) {}
