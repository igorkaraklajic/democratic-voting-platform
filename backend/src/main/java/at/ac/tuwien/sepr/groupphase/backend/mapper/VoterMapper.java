package at.ac.tuwien.sepr.groupphase.backend.mapper;


import at.ac.tuwien.sepr.groupphase.backend.dto.create.VoterCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface VoterMapper {

    // Everything except the email is assigned by JPA / the service when the election is processed.
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "election", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "voterFingerprint", ignore = true)
    @Mapping(target = "votingToken", ignore = true)
    @Mapping(target = "tokenExpiry", ignore = true)
    Voter toEntity(VoterCreateDto dto);
}
