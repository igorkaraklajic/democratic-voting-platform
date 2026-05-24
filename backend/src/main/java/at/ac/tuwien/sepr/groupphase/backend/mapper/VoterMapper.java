package at.ac.tuwien.sepr.groupphase.backend.mapper;


import at.ac.tuwien.sepr.groupphase.backend.dto.create.VoterCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface VoterMapper {

    Voter toEntity(VoterCreateDto dto);
}
