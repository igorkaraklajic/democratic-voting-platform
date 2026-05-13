package at.ac.tuwien.sepr.groupphase.backend.mapper;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import electionguard.keyceremony.KeyCeremonyTrustee;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", uses = {QuestionMapper.class, OptionMapper.class})
public interface ElectionMapper {

    ElectionResponseDto toDto(Election election, KeyCeremonyTrustee secretKey);

    ElectionResponseDto toDto(Election election);

    Election toEntity(ElectionCreateDto dto);
}
