package at.ac.tuwien.sepr.groupphase.backend.mapper;

import at.ac.tuwien.sepr.groupphase.backend.dto.response.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionContextDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {QuestionMapper.class, OptionMapper.class, VoterMapper.class})
public interface ElectionMapper {

    // Explicit mappings are required because this method has two source parameters
    // (Election and SecretKeyDto) and MapStruct can otherwise be ambiguous
    // about which source property should be used for a given target property.
    @Mapping(source = "election.id", target = "electionId")
    @Mapping(source = "secretKey", target = "secretKey")
    ElectionResponseDto toResponseDto(Election election, String secretKey);

    // single-source convenience method
    ElectionContextDto toContextDto(Election election);

    Election toEntity(ElectionCreateDto dto);
}

