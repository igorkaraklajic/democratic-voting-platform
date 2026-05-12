package at.ac.tuwien.sepr.groupphase.backend.mapper;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import electionguard.keyceremony.KeyCeremonyTrustee;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {QuestionMapper.class, OptionMapper.class})
public interface ElectionMapper {
    @Mapping(target = "id", source = "election.id")
    ElectionResponseDto toDto(Election election, KeyCeremonyTrustee secretKey);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "secretKey", ignore = true)
    ElectionResponseDto toDto(Election election);

    Election toEntity(ElectionCreateDto dto);
}

