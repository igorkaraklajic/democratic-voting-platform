package at.ac.tuwien.sepr.groupphase.backend.endpoint;

import at.ac.tuwien.sepr.groupphase.backend.dto.VoterValidationDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.VoterBallotDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.VoterValidationResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import at.ac.tuwien.sepr.groupphase.backend.service.VoterService;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/voter")
public class VoterEndpoint {

    private static final Logger log = LoggerFactory.getLogger(VoterEndpoint.class);

    private final VoterService voterService;

    public VoterEndpoint(VoterService voterService) {
        this.voterService = voterService;
    }

    @PermitAll
    @PostMapping("/validate")
    public VoterValidationResponseDto validateVoter(@Valid @RequestBody VoterValidationDto toValidate) {
        log.trace("validateVoter(fingerprintPresent={})", toValidate.fingerprint() != null && !toValidate.fingerprint().isBlank());
        return voterService.validateVoterFingerprint(toValidate.fingerprint());
    }

    @PermitAll
    @PostMapping("/vote")
    public void vote(@Valid @RequestBody VoterBallotDto toVote) throws ValidationListException {
        log.trace("vote(electionId={}, questions={})", toVote.electionId(), toVote.questions().size());
        voterService.castBallot(toVote);
    }
}
