package at.ac.tuwien.sepr.groupphase.backend.dto;

import java.util.List;

public record ElectionTallyResultsDto(
    String id,
    List<ContestDto> contests
) {}

