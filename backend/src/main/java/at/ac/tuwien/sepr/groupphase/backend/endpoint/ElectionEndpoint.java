package at.ac.tuwien.sepr.groupphase.backend.endpoint;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.exception.NotFoundException;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import at.ac.tuwien.sepr.groupphase.backend.service.ElectionService;
import jakarta.validation.Valid;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/elections")
public class ElectionEndpoint {

    private final ElectionService electionService;

    public ElectionEndpoint(ElectionService electionService) {
        this.electionService = electionService;
    }

    @Secured("ROLE_USER")
    @GetMapping("/{id}")
    public ElectionResponseDto getElectionById(@PathVariable("id") long id) throws NotFoundException {
        return electionService.getElectionById(id);
    }

    @Secured("ROLE_USER")
    @PostMapping
    public ElectionResponseDto createElection(@Valid @RequestBody ElectionCreateDto toCreate) throws ValidationListException {
        return electionService.createElection(toCreate);
    }

    @GetMapping
    @Secured("ROLE_USER")
    public List<ElectionResponseDto> getAllElections() {
        return electionService.getAllElections();
    }
}
