package at.ac.tuwien.sepr.groupphase.backend.dto.ballot;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/**
 * Data transfer object that contains information needed to prove via ZKP that blank votes maintain a specific structure.
 *
 * @param ezero represents the challenge of the message zero, which is 0 when blank vote was not picked and 1 otherwise
 * @param szero represents the response of the message zero
 * @param esigma represents the challenge of the message sigma, which is the sum of the picked votes for a question
 * @param ssigma represents the response of the message sigma
 * @param alphaZero represents the X part of the El Gamal encryption of the message zero
 * @param betaZero represents the Y part of the El Gamal encryption of the message zero
 * @param alphaSigma represents the X part of the El Gamal encryption of the message sigma
 * @param betaSigma represents the Y part of the El Gamal encryption of the message sigma
 *
 */
public record BlankProofDto(
    //variables look like that because of checkstyle
    @NotBlank(message = "eZero must not be blank")
    @JsonProperty("eZero")
    String ezero,

    @NotBlank(message = "sZero must not be blank")
    @JsonProperty("sZero")
    String szero,

    @NotBlank(message = "eSigma must not be blank")
    @JsonProperty("eSigma")
    String esigma,

    @NotBlank(message = "sSigma must not be blank")
    @JsonProperty("sSigma")
    String ssigma,

    @NotBlank(message = "alphaZero must not be blank")
    String alphaZero,

    @NotBlank(message = "betaZero must not be blank")
    String betaZero,

    @NotBlank(message = "alphaSigma must not be blank")
    String alphaSigma,

    @NotBlank(message = "betaSigma must not be blank")
    String betaSigma
) {
}
