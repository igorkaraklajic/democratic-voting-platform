package at.ac.tuwien.sepr.groupphase.backend.dto;

import jakarta.validation.constraints.NotBlank;

public record OptionCreateDto(
    @NotBlank
    String text
) {
}
