package at.ac.tuwien.sepr.groupphase.backend.mapper;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionCreateDTO;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResponseDTO;
import at.ac.tuwien.sepr.groupphase.backend.dto.OptionResponseDTO;
import at.ac.tuwien.sepr.groupphase.backend.dto.QuestionResponseDTO;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.Option;
import at.ac.tuwien.sepr.groupphase.backend.entity.Question;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring", uses = {QuestionMapper.class, OptionMapper.class})
public interface ElectionMapper {

    ElectionResponseDTO toDto(Election election);

    Election toEntity(ElectionCreateDTO dto);
}
