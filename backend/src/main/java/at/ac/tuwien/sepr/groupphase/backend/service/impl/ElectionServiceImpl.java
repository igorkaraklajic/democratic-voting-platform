package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.ElectionContainer;
import at.ac.tuwien.sepr.groupphase.backend.ElectionGuardService;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.entity.Option;
import at.ac.tuwien.sepr.groupphase.backend.entity.Question;
import at.ac.tuwien.sepr.groupphase.backend.exception.NotFoundException;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import at.ac.tuwien.sepr.groupphase.backend.mapper.ElectionMapper;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.ElectionService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ElectionServiceImpl implements ElectionService {

    private final ElectionRepository electionRepository;
    private final ElectionMapper electionMapper;
    private final ElectionValidator electionValidator;

    private final ElectionGuardService electionGuardService;

    public ElectionServiceImpl(ElectionRepository electionRepository,
                               ElectionMapper electionMapper,
                               ElectionValidator electionValidator,
                               ElectionGuardService electionGuardService) {
        this.electionRepository = electionRepository;
        this.electionMapper = electionMapper;
        this.electionValidator = electionValidator;
        this.electionGuardService = electionGuardService;
    }

    @Override
    @Transactional
    public ElectionResponseDto getElectionById(long id) throws NotFoundException {
        return electionRepository.findById(id)
                .map(electionMapper::toDto)
                .orElseThrow(() -> new NotFoundException("Election not found"));
    }

    @Override
    @Transactional
    public List<ElectionResponseDto> getAllElections() {
        return electionRepository.findAll()
            .stream()
            .map(electionMapper::toDto)
            .toList();
    }

    @Override
    @Transactional
    public ElectionResponseDto createElection(ElectionCreateDto toCreate) throws ValidationListException {
        //TODO Validate data (endent after startat, no invalid characters)
        electionValidator.validate(toCreate);

        Election election = electionMapper.toEntity(toCreate);
        election.setStatus(ElectionStatus.ACTIVE);

        //this tells every question what its corresponding election is
        //and every option what its corresponding question is
        if (election.getQuestions() != null) {
            for (Question question : election.getQuestions()) {
                question.setElection(election);

                if (question.getOptions() != null) {
                    for (Option option : question.getOptions()) {
                        option.setQuestion(question);
                    }
                }
            }
        }


        Election created = electionRepository.save(election);
        ElectionContainer electionContainer = electionGuardService.initializeElection(toCreate);

        return electionMapper.toDto(created, electionContainer.component4());
    }
}
