package at.ac.tuwien.sepr.groupphase.backend.endpoint;

import java.util.List;

/**
 * Represents a Data Transfer Object (DTO) for validation errors returned in REST responses.
 * This record encapsulates a summary message along with a list of specific validation errors.
 *
 * @param message summary message
 * @param errors  more detailed list of errors that occurred
 */
public record ValidationErrorRestDto(
        String message,
        List<String> errors
) {
}
