package at.ac.tuwien.sepr.groupphase.backend.mapper;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionContextDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.SecretKeyDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import electionguard.keyceremony.KeyCeremonyTrustee;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {QuestionMapper.class, OptionMapper.class, VoterMapper.class})
public interface ElectionMapper {

    // Explicit mappings are required because this method has two source parameters
    // (Election and SecretKeyDto) and MapStruct can otherwise be ambiguous
    // about which source property should be used for a given target property.
    @Mapping(source = "election.id", target = "id")
    ElectionResponseDto toResponseDto(Election election, SecretKeyDto secretKeyDto);


    @Mapping(source = "election.id", target = "id")
    ElectionContextDto toContextDto(Election election, SecretKeyDto secretKeyDto);

    // single-source convenience method
    ElectionContextDto toContextDto(Election election);

    Election toEntity(ElectionCreateDto dto);

}

