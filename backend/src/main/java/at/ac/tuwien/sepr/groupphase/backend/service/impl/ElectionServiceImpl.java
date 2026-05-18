package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.ElectionContainer;
import at.ac.tuwien.sepr.groupphase.backend.ElectionGuardService;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.entity.Option;
import at.ac.tuwien.sepr.groupphase.backend.entity.Question;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.exception.NotFoundException;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import at.ac.tuwien.sepr.groupphase.backend.mapper.ElectionMapper;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.ElectionService;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

@Service
public class ElectionServiceImpl implements ElectionService {

    private static final Logger log = LoggerFactory.getLogger(ElectionServiceImpl.class);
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
    public ElectionResponseDto updateElection(long id, ElectionCreateDto toUpdate) throws NotFoundException, ValidationListException {
        log.trace("updateElection({}, {})", id, toUpdate);

        if (!electionRepository.existsById(id)) {
            throw new NotFoundException("Election not found");
        }
        Election old = electionRepository.getReferenceById(id);

        ArrayList<String> message = new ArrayList<String>();

        /* TODO Uncomment after merge. At time of coding there is no SCHEDULED yet.
        if (!old.getStatus().equals(ElectionStatus.SCHEDULED)) {
            message.add("Election cant be updated after start");
        }
        */
        if (!old.getCreatorId().equals(toUpdate.creatorId())) {
            message.add("User cannot update election of other User.");
        }
        if (!message.isEmpty()) {
            throw new ValidationListException("Validation failed", message);
        }

        electionValidator.validate(toUpdate);
        Election election = electionMapper.toEntity(toUpdate);
        election.setId(id);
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

        Election updated = electionRepository.save(election);
        return electionMapper.toDto(updated);
    }

    @Override
    @Transactional
    public ElectionResponseDto createElection(ElectionCreateDto toCreate) throws ValidationListException {
        log.trace("createElection({})",  toCreate);
        electionValidator.validate(toCreate);

        Election election = electionMapper.toEntity(toCreate);
        if (election.getVoters() != null) {
            for (Voter voter : election.getVoters()) {
                voter.setElection(election);
                voter.setStatus(VoterStatus.PENDING);
                voter.setVoterFingerprint("TESTPURPOSE"); //TODO change
            }
        }
        //For now, we hardcode the status to scheduled.
        //One cannot create closed Elections. If election start date is set to "in a minute",
        // the election will start in a minute
        election.setStatus(ElectionStatus.SCHEDULED);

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
