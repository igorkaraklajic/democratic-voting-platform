package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.dto.VoterCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.VoterResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.VoterValidationResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.mapper.VoterMapper;
import at.ac.tuwien.sepr.groupphase.backend.repository.VoterRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.ElectionService;
import at.ac.tuwien.sepr.groupphase.backend.service.VoterService;
import jakarta.validation.ValidationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VoterServiceImpl implements VoterService {

    private final VoterRepository voterRepository;
    private final VoterMapper voterMapper;
    private final ElectionService electionService;

    public VoterServiceImpl(VoterRepository voterRepository, VoterMapper voterMapper, ElectionService electionService) {
        this.voterRepository = voterRepository;
        this.voterMapper = voterMapper;
        this.electionService = electionService;
    }

    @Override
    @Transactional(readOnly = true)
    public VoterValidationResponseDto validateVoterFingerprint(String fingerprint) {
        Voter voter = voterRepository.findByVoterFingerprint(fingerprint)
                                     .orElseThrow(() -> new ValidationException("Voter not found"));

        if (voter.getStatus().equals(VoterStatus.VOTED)) {
            throw new ValidationException("Voter has already voted for this election");
        }

        return new VoterValidationResponseDto(voter.getElectionId(), voter.getStatus());
    }

    @Override
    @Transactional
    public VoterResponseDto createVoter(VoterCreateDto toCreate) {
        electionService.getElectionById(toCreate.electionId());
        voterRepository.findByVoterFingerprint(toCreate.voterFingerprint())
            .ifPresent(a -> {
                throw new ValidationException("Another voter with the same fingerprint has been found");
            });
        Voter voter = voterMapper.toEntity(toCreate);
        voter.setStatus(VoterStatus.INVITED);
        return voterMapper.toDto(voterRepository.save(voter));
    }
}
