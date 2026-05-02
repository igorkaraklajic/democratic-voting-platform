package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionCreateDTO;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResponseDTO;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.Option;
import at.ac.tuwien.sepr.groupphase.backend.entity.Question;
import at.ac.tuwien.sepr.groupphase.backend.mapper.ElectionMapper;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.ElectionService;
import jakarta.transaction.Transactional;
import jakarta.validation.ValidationException;
import org.springframework.stereotype.Service;

@Service
public class ElectionServiceImpl implements ElectionService {

    private final ElectionRepository electionRepository;
    private final ElectionMapper electionMapper;

    public ElectionServiceImpl(ElectionRepository electionRepository, ElectionMapper electionMapper) {
        this.electionRepository = electionRepository;
        this.electionMapper = electionMapper;
    }

    @Override
    @Transactional
    public ElectionResponseDTO getElectionById(long id) {
        return electionRepository.findById(id)
                .map(electionMapper::toDto)
                .orElseThrow(() -> new ValidationException("Election not found"));
    }

    @Override
    @Transactional
    public ElectionResponseDTO createElection(ElectionCreateDTO toCreate) {
        //TODO Validate data (endent after startat, no invalid characters)
        Election election = electionMapper.toEntity(toCreate);

        //this tells every question what its corresponding election is
        //and every option what its corresponding question is
        if (election.getQuestions() != null) {
            for (Question question : election.getQuestions()) {
                question.setElection(election);

                if (question.getOptions() != null) {
                    for (Option option : question.getOptions())
                        option.setQuestion(question);
                }
            }
        }


        Election created = electionRepository.save(election);
        return electionMapper.toDto(created);
    }
}
