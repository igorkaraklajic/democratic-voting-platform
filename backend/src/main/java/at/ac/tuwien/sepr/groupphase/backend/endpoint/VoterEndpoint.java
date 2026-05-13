package at.ac.tuwien.sepr.groupphase.backend.endpoint;

import at.ac.tuwien.sepr.groupphase.backend.dto.VoterCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.VoterResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.VoterValidationDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.VoterValidationResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.service.VoterService;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/voter")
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

    @Secured("ROLE_USER")
    @PostMapping("/create")
    public VoterResponseDto createVoter(@Valid @RequestBody VoterCreateDto toCreate) {
        return voterService.createVoter(toCreate);
    }
}
