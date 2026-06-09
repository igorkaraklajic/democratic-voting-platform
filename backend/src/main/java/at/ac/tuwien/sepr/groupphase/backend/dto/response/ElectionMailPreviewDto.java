package at.ac.tuwien.sepr.groupphase.backend.dto.response;

/**
 * Mail preview shown to election administrators before invitations are sent.
 *
 * @param text complete plain-text mail body
 */
public record ElectionMailPreviewDto(
    String text
) {
}
