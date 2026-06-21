package at.ac.tuwien.sepr.groupphase.backend.dto.ballot;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

/**
 * Data Transfer Object representing an individual ballot question containing a collection of
 * encrypted choices and a master aggregate questionnaire validation proof.
 * When validating this object, the verification engine must process the array list of options,
 * verify each entry's isolated {@link DisjunctiveZkpDto}, and finally cross-examine the computed product
 * of the options against the provided parent {@link OverallZkpDto} fields to certify ballot integrity.
 *
 * @param questionId The positive database primary identifier of the target election question being voted on.
 * @param options The non-empty list validation array holding individual encrypted selections and their isolated boundary constraints.
 * @param overallZkp The master aggregation proof establishing that the sum total of picked options for this question adheres to the target constant constraint.
 */
public record QuestionBallotDto(
    @NotNull(message = "Question ID must be provided")
    @Positive
    Long questionId,

    @NotNull(message = "Question type must be provided")
    String questionType,

    @NotNull(message = "Question min must be provided")
    Integer questionMin,

    @NotNull(message = "Question max must be provided")
    Integer questionMax,

    @Valid
    @NotEmpty(message = "Options list must not be empty")
    List<OptionBallotDto> options,

    @Valid
    @NotNull(message = "Overall Sum Zero-Knowledge Proof must be provided")
    OverallZkpDto overallZkp,

    @Valid
    @NotNull(message = "Blank Zero-Knowledge Proof must be provided")
    BlankProofDto blankProof
) {
}