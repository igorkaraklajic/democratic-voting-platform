package at.ac.tuwien.sepr.groupphase.backend.mapper;

import at.ac.tuwien.sepr.groupphase.backend.dto.OptionCreateDTO;
import at.ac.tuwien.sepr.groupphase.backend.dto.OptionResponseDTO;
import at.ac.tuwien.sepr.groupphase.backend.entity.Option;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface OptionMapper {

    OptionResponseDTO toDto(Option option);

    Option toEntity(OptionResponseDTO optionResponseDTO);

    Option toEntity(OptionCreateDTO optionCreateDTO);
}
