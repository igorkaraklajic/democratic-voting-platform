package at.ac.tuwien.sepr.groupphase.backend.endpoint;

import at.ac.tuwien.sepr.groupphase.backend.entity.VerificationCode;
import at.ac.tuwien.sepr.groupphase.backend.repository.VerificationCodeRepository;
import jakarta.annotation.security.PermitAll;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.context.annotation.Profile;
import org.springframework.web.server.ResponseStatusException;

/**
 * Controller that exposes verification codes for E2E testing.
 * Keep this restricted to non-production deployments.
 */
@Profile("test")
@RestController
@RequestMapping("/api/v1/test")
public class TestController {

    private static final Logger log = LoggerFactory.getLogger(TestController.class);
    private final VerificationCodeRepository verificationCodeRepository;

    public TestController(VerificationCodeRepository verificationCodeRepository) {
        this.verificationCodeRepository = verificationCodeRepository;
    }

    /**
     * Retrieves the verification code for a given user ID.
     * This endpoint is used by E2E tests to retrieve verification codes without access to email.
     *
     * @param userId The ID of the user
     * @return The verification code wrapped in a DTO
     * @throws ResponseStatusException 404 if no verification code is found for the user
     */
    @PermitAll
    @GetMapping("/verification-code/{userId}")
    public VerificationCodeDto getVerificationCode(@PathVariable("userId") Long userId) {
        log.debug("Retrieving verification code for user {}", userId);

        VerificationCode verificationCode = verificationCodeRepository.findByUserId(userId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "No verification code found for user with ID: " + userId
            ));

        return new VerificationCodeDto(verificationCode.getCode());
    }

    /**
     * DTO for returning verification codes in test endpoints.
     */
    public record VerificationCodeDto(String code) {}
}
