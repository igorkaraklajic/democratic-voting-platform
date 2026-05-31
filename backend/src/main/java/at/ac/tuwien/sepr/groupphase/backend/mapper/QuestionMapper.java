package at.ac.tuwien.sepr.groupphase.backend.mapper;

import at.ac.tuwien.sepr.groupphase.backend.dto.create.QuestionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.QuestionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Question;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {OptionMapper.class})
public interface QuestionMapper {

    @Mapping(source = "options", target = "options")
    QuestionResponseDto toDto(Question question);

    Question toEntity(QuestionCreateDto dto);
}
