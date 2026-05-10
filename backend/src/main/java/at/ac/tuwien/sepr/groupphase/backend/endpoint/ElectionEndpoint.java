package at.ac.tuwien.sepr.groupphase.backend.endpoint;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.service.ElectionService;
import jakarta.validation.Valid;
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

    @GetMapping("/{id}")
    public ElectionResponseDto getElectionById(@PathVariable("id") long id) {
        return electionService.getElectionById(id);
    }

    @PostMapping
    public ElectionResponseDto createElection(@Valid @RequestBody ElectionCreateDto toCreate) {
        return electionService.createElection(toCreate);
    }

    @GetMapping
    public List<ElectionResponseDto> getAllElections() {
        return electionService.getAllElections();
    }
}
