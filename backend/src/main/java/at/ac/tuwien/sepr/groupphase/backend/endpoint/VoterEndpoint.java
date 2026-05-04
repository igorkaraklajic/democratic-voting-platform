package at.ac.tuwien.sepr.groupphase.backend.endpoint;

import at.ac.tuwien.sepr.groupphase.backend.dto.VoterCreateDTO;
import at.ac.tuwien.sepr.groupphase.backend.dto.VoterResponseDTO;
import at.ac.tuwien.sepr.groupphase.backend.service.VoterService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/voter")
public class VoterEndpoint {

    private final VoterService voterService;

    public VoterEndpoint(VoterService voterService) {
        this.voterService = voterService;
    }

    @PostMapping("/validate")
    public VoterResponseDTO validateVoter(@RequestBody String fingerprint) {
        return voterService.getVoterByFingerprint(fingerprint);
    }

    @PostMapping("/create")
    public VoterResponseDTO createVoter(@Valid @RequestBody VoterCreateDTO toCreate) {
        return voterService.createVoter(toCreate);
    }
}
