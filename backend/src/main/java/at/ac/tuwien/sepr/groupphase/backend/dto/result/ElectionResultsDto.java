package at.ac.tuwien.sepr.groupphase.backend.dto.result;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Result of election.
 *
 * @param electionId electionId of the election
 * @param eligibleVoterCount number of voters allowed to vote in this election
 * @param castBallotCount number of encrypted ballots submitted for this election
 * @param voterTurnout final turnout as ballots divided by eligible voters, between 0.0 and 1.0
 * @param questions results of each question in election
 */
public record ElectionResultsDto(
    Long electionId,
    String title,
    String description,
    OffsetDateTime startAt,
    OffsetDateTime endAt,
    int eligibleVoterCount,
    int castBallotCount,
    float voterTurnout,
    List<QuestionResultDto> questions
) {}
