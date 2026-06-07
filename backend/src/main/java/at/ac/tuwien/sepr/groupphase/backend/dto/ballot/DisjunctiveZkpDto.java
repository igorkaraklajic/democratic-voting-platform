package at.ac.tuwien.sepr.groupphase.backend.dto.ballot;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO representing the non-interactive Chaum-Pedersen disjunctive
 * zero-knowledge proof (ZKP) parameters for an individual ballot option.
 * This proof demonstrates to the verifier that the underlying choice value \( m \) is strictly
 * a member of the set {0, 1} (i.e., either selected or unselected), without revealing which specific
 * selection was made by the voter.
 * Note for implementation: Since these cryptographic numbers are big 2048-bit values,
 * they are transmitted as hexadecimal or decimal string representations. They must be parsed into
 * {@link java.math.BigInteger} within the service layer to execute verification formulas modulo \( Q \).
 *
 * @param e0 The challenge component for the simulated or real proof branch where the vote choice \( m = 0 \).
 * @param e1 The challenge component for the simulated or real proof branch where the vote choice \( m = 1 \).
 * @param s0 The response parameter (exponent) corresponding to the \( m = 0 \) branch verification equation.
 * @param s1 The response parameter (exponent) corresponding to the \( m = 1 \) branch verification equation.
 */
public record DisjunctiveZkpDto(
    @NotBlank(message = "e0 parameter must not be blank")
    String e0,

    @NotBlank(message = "e1 parameter must not be blank")
    String e1,

    @NotBlank(message = "s0 parameter must not be blank")
    String s0,

    @NotBlank(message = "s1 parameter must not be blank")
    String s1
) {
}