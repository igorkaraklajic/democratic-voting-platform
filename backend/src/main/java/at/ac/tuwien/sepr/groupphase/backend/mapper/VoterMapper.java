package at.ac.tuwien.sepr.groupphase.backend.mapper;


import at.ac.tuwien.sepr.groupphase.backend.dto.VoterCreateDTO;
import at.ac.tuwien.sepr.groupphase.backend.dto.VoterResponseDTO;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface VoterMapper {

    VoterResponseDTO toDto(Voter election);

    Voter toEntity(VoterCreateDTO dto);
}
