package at.ac.tuwien.sepr.groupphase.backend.mapper;

import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionUpdateDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionContextDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;


@Mapper(componentModel = "spring", uses = {QuestionMapper.class, OptionMapper.class, VoterMapper.class})
public interface ElectionMapper {

    // single-source convenience method
    @Mapping(target = "eligibleVoterCount", expression = "java(calculateEligibleVoterCount(election))")
    @Mapping(target = "castBallotCount", expression = "java(calculateCastBallotCount(election))")
    @Mapping(target = "voterTurnout", expression = "java(calculateVoterTurnout(election))")
    ElectionContextDto toContextDto(Election election);

    Election toEntity(ElectionCreateDto dto);

    Election toEntity(ElectionUpdateDto dto);

    /**
     * Calculates live turnout from already persisted ballots and eligible voters.
     */
    default float calculateVoterTurnout(Election election) {
        int eligibleVoterCount = calculateEligibleVoterCount(election);
        if (eligibleVoterCount == 0) {
            return 0.0f;
        }

        return (float) calculateCastBallotCount(election) / eligibleVoterCount;
    }

    default int calculateEligibleVoterCount(Election election) {
        return election == null || election.getVoters() == null ? 0 : election.getVoters().size();
    }

    default int calculateCastBallotCount(Election election) {
        return election == null || election.getEncryptedBallots() == null ? 0 : election.getEncryptedBallots().size();
    }
}
