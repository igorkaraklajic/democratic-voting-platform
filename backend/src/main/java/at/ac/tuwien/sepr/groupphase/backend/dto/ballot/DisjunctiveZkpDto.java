package at.ac.tuwien.sepr.groupphase.backend.dto.ballot;

import jakarta.validation.constraints.NotEmpty;

/**
 * DTO representing the non-interactive Chaum-Pedersen disjunctive
 * zero-knowledge proof (ZKP) parameters for an individual ballot option.
 * This proof demonstrates to the verifier that the underlying choice value \( m \) is strictly
 * a member of the set {min, max}, without revealing which specific
 * selection was made by the voter.
 * Note for implementation: Since these cryptographic numbers are big 2048-bit values,
 * they are transmitted as hexadecimal or decimal string representations. They must be parsed into
 * {@link java.math.BigInteger} within the service layer to execute verification formulas modulo \( Q \).
 *
 * @param e The challenge component for the simulated or real proof branch.
 * @param s The response parameter (exponent).
 */
public record DisjunctiveZkpDto(
    @NotEmpty(message = "e parameter must not be blank")
    String[] e,

    @NotEmpty(message = "s parameter must not be blank")
    String[] s
) {
}