package at.ac.tuwien.sepr.groupphase.backend.endpoint;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionContextDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResultsRequestDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionUpdateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.ElectionMailPreviewDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.result.ElectionResultsDto;
import at.ac.tuwien.sepr.groupphase.backend.exception.NotFoundException;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import at.ac.tuwien.sepr.groupphase.backend.service.ElectionService;
import at.ac.tuwien.sepr.groupphase.backend.service.UserService;

import jakarta.validation.Valid;
import jakarta.validation.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/elections")
public class ElectionEndpoint {

    private static final Logger log = LoggerFactory.getLogger(ElectionEndpoint.class);
    private final ElectionService electionService;
    private final UserService userService;

    public ElectionEndpoint(ElectionService electionService, UserService userService) {
        this.electionService = electionService;
        this.userService = userService;
    }

    @Secured("ROLE_USER")
    @GetMapping("/mail-preview")
    public ElectionMailPreviewDto getElectionMailPreview(@RequestParam(value = "customMail", required = false) String customMail, Principal principal,
        @RequestHeader(value = HttpHeaders.ACCEPT_LANGUAGE, required = false) String acceptLanguage) {
        log.trace("getElectionMailPreview()");
        String creatorEmail = principal.getName();
        userService.updatePreferredLanguage(creatorEmail, acceptLanguage);
        return electionService.getElectionMailPreview(customMail, creatorEmail);
    }

    @Secured("ROLE_USER")
    @GetMapping("/{id}")
    public ElectionContextDto getElectionById(@PathVariable("id") long id, Principal principal) throws NotFoundException {
        String creatorEmail = principal.getName();
        log.trace("getElectionById(id={}, creatorEmail={})", id, creatorEmail);
        return electionService.getElectionById(id, creatorEmail);
    }

    @Secured("ROLE_USER")
    @PutMapping("/{id}")
    public ElectionResponseDto updateElection(@PathVariable("id") long id, @Valid @RequestBody ElectionUpdateDto toUpdate, Principal principal,
        @RequestHeader(value = HttpHeaders.ACCEPT_LANGUAGE, required = false) String acceptLanguage) throws NotFoundException, ValidationListException {

        String creatorEmail = principal.getName();
        log.trace("updateElection(id={}, creatorEmail={}, questions={}, voters={})",
            id, creatorEmail, toUpdate.questions().size(), toUpdate.voters().size());
        userService.updatePreferredLanguage(creatorEmail, acceptLanguage);
        return electionService.updateElection(id, toUpdate, creatorEmail);
    }

    @Secured("ROLE_USER")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public ElectionResponseDto createElection(@Valid @RequestBody ElectionCreateDto toCreate, Principal principal,
        @RequestHeader(value = HttpHeaders.ACCEPT_LANGUAGE, required = false) String acceptLanguage) throws ValidationListException {
        String creatorEmail = principal.getName();
        log.trace("createElection(creatorEmail={}, questions={}, voters={})",
            creatorEmail, toCreate.questions().size(), toCreate.voters().size());
        userService.updatePreferredLanguage(creatorEmail, acceptLanguage);
        return electionService.createElection(toCreate, creatorEmail);
    }

    @GetMapping
    @Secured("ROLE_USER")
    //Spring hands over the verified JWT Token and creates a temporary security object
    //in memory called Principal. With it the method can easily read the user's name
    public List<ElectionContextDto> getElectionsByCreator(Principal principal) {
        String creatorEmail = principal.getName();
        log.trace("getElectionsByCreator(creatorEmail={})", creatorEmail);
        return electionService.getElectionsByCreator(creatorEmail);
    }


    @PostMapping("/results")
    @Secured("ROLE_USER")
    public ElectionResultsDto getElectionResults(@RequestBody @Valid ElectionResultsRequestDto electionResultsRequestDto, Principal principal) throws NotFoundException, ValidationException {
        log.trace("getElectionResults({})", electionResultsRequestDto);
        String creatorEmail = principal.getName();
        log.trace("getElectionResults(electionId={}, creatorEmail={})", electionResultsRequestDto.electionId(), creatorEmail);
        return electionService.getElectionResults(electionResultsRequestDto, creatorEmail);
    }

    @Secured("ROLE_USER")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteElection(@PathVariable("id") long id, Principal principal) throws NotFoundException, ValidationListException {
        log.trace("deleteElection({})", id);
        String creatorEmail = principal.getName();
        log.trace("deleteElection(id={}, creatorEmail={})", id, creatorEmail);
        electionService.deleteElection(id, creatorEmail);
    }
}
