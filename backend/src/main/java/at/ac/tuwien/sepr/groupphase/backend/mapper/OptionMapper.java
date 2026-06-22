package at.ac.tuwien.sepr.groupphase.backend.mapper;

import at.ac.tuwien.sepr.groupphase.backend.dto.create.OptionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.OptionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Option;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OptionMapper {

    OptionResponseDto toDto(Option option);

    Option toEntity(OptionResponseDto optionResponseDto);

    // id and the back-reference to the question are assigned by JPA / the service, not the create DTO.
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "question", ignore = true)
    Option toEntity(OptionCreateDto optionCreateDto);
}
