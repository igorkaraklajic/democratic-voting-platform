package at.ac.tuwien.sepr.groupphase.backend.mapper;

import at.ac.tuwien.sepr.groupphase.backend.dto.create.OptionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.OptionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Option;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface OptionMapper {

    OptionResponseDto toDto(Option option);

    Option toEntity(OptionResponseDto optionResponseDto);

    Option toEntity(OptionCreateDto optionCreateDto);
}
