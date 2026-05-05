package at.ac.tuwien.sepr.groupphase.backend.mapper;


import at.ac.tuwien.sepr.groupphase.backend.dto.VoterCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.VoterResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface VoterMapper {

    VoterResponseDto toDto(Voter election);

    Voter toEntity(VoterCreateDto dto);
}
