package at.ac.tuwien.sepr.groupphase.backend.endpoint;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionContextDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionDecryptDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.result.ElectionResultsDto;
import at.ac.tuwien.sepr.groupphase.backend.exception.NotFoundException;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import at.ac.tuwien.sepr.groupphase.backend.service.ElectionService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.validation.ValidationException;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.List;

@RestController
@RequestMapping("/api/elections")
public class ElectionEndpoint {

    private static final Logger log = LoggerFactory.getLogger(ElectionEndpoint.class);
    private final ElectionService electionService;

    public ElectionEndpoint(ElectionService electionService) {
        this.electionService = electionService;
    }

    @Secured("ROLE_USER")
    @GetMapping("/{id}")
    public ElectionContextDto getElectionById(@PathVariable("id") long id) throws NotFoundException {
        return electionService.getElectionById(id);
    }

    @Secured("ROLE_USER")
    @PutMapping("/{id}")
    public ElectionResponseDto updateElection(@PathVariable("id") long id, @Valid @RequestBody ElectionCreateDto toUpdate) throws NotFoundException, ValidationListException {
        log.trace("updateElection({}, {})", id, toUpdate);
        return electionService.updateElection(id, toUpdate);
    }

    @Secured("ROLE_USER")
    @PostMapping
    public ElectionResponseDto createElection(@Valid @RequestBody ElectionCreateDto toCreate) throws ValidationListException {
        return electionService.createElection(toCreate);
    }

    @GetMapping
    @Secured("ROLE_USER")
    public List<ElectionContextDto> getAllElections() {
        return electionService.getAllElections();
    }


    @PostMapping("/results")
    @Secured("ROLE_USER")
    public ElectionResultsDto getElectionResults(@RequestBody @Valid ElectionDecryptDto electionDecryptDto) throws NotFoundException, ValidationException {
        log.trace("getElectionResults({})", electionDecryptDto);
        return electionService.getElectionResults(electionDecryptDto);
    }

    @Secured("ROLE_USER")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteElection(@PathVariable("id") long id) throws NotFoundException, ValidationListException {
        log.trace("deleteElection({})", id);
        electionService.deleteElection(id);
    }
}
