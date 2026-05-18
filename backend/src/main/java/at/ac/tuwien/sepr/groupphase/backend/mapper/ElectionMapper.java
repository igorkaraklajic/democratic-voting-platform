package at.ac.tuwien.sepr.groupphase.backend.mapper;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import electionguard.keyceremony.KeyCeremonyTrustee;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;

@Mapper(componentModel = "spring", uses = {QuestionMapper.class, OptionMapper.class, VoterMapper.class})
public interface ElectionMapper {

    // Explicit mappings are required because this method has two source parameters
    // (Election and KeyCeremonyTrustee) and MapStruct can otherwise be ambiguous
    // about which source property should be used for a given target property.
    @Mapping(source = "election.id", target = "id")
    @Mapping(source = "election.creatorId", target = "creatorId")
    @Mapping(source = "election.title", target = "title")
    @Mapping(source = "election.description", target = "description")
    @Mapping(source = "election.status", target = "status")
    @Mapping(source = "election.startAt", target = "startAt")
    @Mapping(source = "election.endAt", target = "endAt")
    @Mapping(source = "election.questions", target = "questions")
    @Mapping(source = "secretKey", target = "secretKey")
    ElectionResponseDto toDto(Election election, KeyCeremonyTrustee secretKey);

    // single-source convenience method
    ElectionResponseDto toDto(Election election);

    // MapStruct cannot map OffsetDateTime -> LocalDateTime automatically, so
    // provide a mapping method to allow converting fields when creating the entity
    Election toEntity(ElectionCreateDto dto);

    @SuppressWarnings("unused")
    default LocalDateTime map(OffsetDateTime value) {
        return value == null ? null : value.toLocalDateTime();
    }
}

