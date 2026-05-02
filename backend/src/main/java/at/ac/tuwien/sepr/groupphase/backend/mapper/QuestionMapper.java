package at.ac.tuwien.sepr.groupphase.backend.mapper;

import at.ac.tuwien.sepr.groupphase.backend.dto.QuestionCreateDTO;
import at.ac.tuwien.sepr.groupphase.backend.dto.QuestionResponseDTO;
import at.ac.tuwien.sepr.groupphase.backend.entity.Question;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface QuestionMapper {

    QuestionResponseDTO toDto(Question question);
    Question toEntity(QuestionCreateDTO dto);
}
