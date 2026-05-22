package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ElectionProcessor {

    private static final Logger log = LoggerFactory.getLogger(ElectionProcessor.class);
    private final ElectionRepository electionRepository;
    private final EmailService emailService;

    public ElectionProcessor(ElectionRepository electionRepository, EmailService emailService) {
        this.electionRepository = electionRepository;
        this.emailService = emailService;
    }

    @Transactional
    public void startSingleElection(long electionId) {
        log.info("startSingleElection({})", electionId);
        Election election = electionRepository.getReferenceById(electionId);
        election.setStatus(ElectionStatus.ACTIVE);
        sendMailsToPendingVoters(election);
        electionRepository.save(election);
    }

    @Transactional
    public void sendMailsToPendingVoters(Election election) {
        List<Voter> voterList = election.getVoters();
        for (Voter voter : voterList) {
            if (voter.getStatus().equals(VoterStatus.PENDING)) {
                emailService.sendCustomEmail(voter, election.getTitle(), election.getCustomMail());
            }
        }
    }

    @Transactional
    public void stopSingleElection(long electionId) {
        log.info("endSingleElection({})", electionId);
        Election election = electionRepository.getReferenceById(electionId);
        election.setStatus(ElectionStatus.CLOSED);
        electionRepository.save(election);
    }
}
