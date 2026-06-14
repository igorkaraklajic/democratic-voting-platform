package at.ac.tuwien.sepr.groupphase.backend.mapper;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionContextDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;


@Mapper(componentModel = "spring", uses = {QuestionMapper.class, OptionMapper.class, VoterMapper.class})
public interface ElectionMapper {

    // single-source convenience method
    @Mapping(target = "voterTurnout", expression = "java(calculateVoterTurnout(election))")
    ElectionContextDto toContextDto(Election election);

    Election toEntity(ElectionCreateDto dto);

    /**
     * Calculates live turnout from already persisted ballots and eligible voters.
     */
    default float calculateVoterTurnout(Election election) {
        if (election == null || election.getVoters() == null || election.getVoters().isEmpty()) {
            return 0.0f;
        }

        int ballotCount = election.getEncryptedBallots() == null ? 0 : election.getEncryptedBallots().size();
        return (float) ballotCount / election.getVoters().size();
    }
}

