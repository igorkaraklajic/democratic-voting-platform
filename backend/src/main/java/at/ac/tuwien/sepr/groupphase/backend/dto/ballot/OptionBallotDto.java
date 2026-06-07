package at.ac.tuwien.sepr.groupphase.backend.dto.ballot;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * DTO representing a single encrypted selection choice on the ballot,
 * bundled with its individual structural disjunctive validity proof.
 * The parameters {@code x} and {@code y} constitute a standard multiplicative ElGamal ciphertext pair
 * (\(x = g^r \pmod P\), \(y = h^r \cdot g^m \pmod P\)), concealing the plain text vote choice \( m \in \{0, 1\} \).
 *
 * @param optionId The positive database primary identifier of the specific target election question option.
 * @param x The public blinding part of the ElGamal ciphertext (\(g^r \pmod P\)), passed as a string representation of a large integer.
 * @param y The encrypted payload part of the ElGamal ciphertext (\(h^r \cdot g^m \pmod P\)), passed as a string representation of a large integer.
 * @param disjunctiveZkp The nested cryptographic parameters used to verify that this option's secret vote value is strictly either a 0 or a 1.
 */
public record OptionBallotDto(
    @NotNull(message = "Option ID must be provided")
    @Positive
    Long optionId,

    @NotBlank(message = "Ciphertext x component must not be blank")
    String x,

    @NotBlank(message = "Ciphertext y component must not be blank")
    String y,

    @Valid
    @NotNull(message = "Disjunctive Zero-Knowledge Proof must be provided")
    DisjunctiveZkpDto disjunctiveZkp
) {
}