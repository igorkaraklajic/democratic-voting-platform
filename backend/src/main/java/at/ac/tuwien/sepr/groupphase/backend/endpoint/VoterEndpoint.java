package at.ac.tuwien.sepr.groupphase.backend.endpoint;

import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.VoterBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.VoterValidationDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.VoterValidationResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.service.VoterService;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/api/voter",
    consumes = MediaType.APPLICATION_JSON_VALUE,
    produces = MediaType.APPLICATION_JSON_VALUE)
public class VoterEndpoint {

    private final VoterService voterService;

    public VoterEndpoint(VoterService voterService) {
        this.voterService = voterService;
    }

    @PermitAll
    @PostMapping("/validate")
    public VoterValidationResponseDto validateVoter(@Valid @RequestBody VoterValidationDto toValidate) {
        return voterService.validateVoterFingerprint(toValidate.fingerprint());
    }

    @PermitAll
    @PostMapping("/vote")
    public String vote(@Valid @RequestBody VoterBallotDto toVote) {
        return voterService.castBallot(toVote);
    }
}
