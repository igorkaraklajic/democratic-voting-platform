package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ElectionScheduleService {
    private static final Logger log = LoggerFactory.getLogger(ElectionScheduleService.class);
    private final ElectionRepository electionRepository;
    private final ElectionProcessor electionProcessor;
    private final UserRepository userRepository;

    public ElectionScheduleService(ElectionRepository electionRepository,
                                   ElectionProcessor electionProcessor, UserRepository userRepository) {
        this.electionRepository = electionRepository;
        this.electionProcessor = electionProcessor;
        this.userRepository = userRepository;
    }

    @Scheduled(fixedRate = 600, initialDelay = 0) //every minute
    public void updateElectionStatus() {
        log.debug("Election schedule service");

        stopElections();
        startElections();
        resendMails();
    }

    private void stopElections() {
        log.debug("Stopping election schedule service");
        List<Election> toStopList = electionRepository.getElectionsToStop();
        for (Election election : toStopList) {
            try {
                electionProcessor.stopSingleElection(election.getId());
            } catch (Exception ex) {
                log.error("Could not stop election: \n{}", ex.getMessage(), ex);
            }
        }
    }

    private void startElections() {
        log.debug("Starting election schedule service");

        List<Election> toStartList = electionRepository.getElectionsToStart();
        for (Election election : toStartList) {
            electionProcessor.startSingleElection(election.getId());
        }
    }

    private void resendMails() {
        log.debug("retrying sending mails resendMails()");

        List<Election> electionsWithPendingVoters = electionRepository.getActiveElectionsWithPendingVoters();
        for (Election election : electionsWithPendingVoters) {
            ApplicationUser user = userRepository.getReferenceById(election.getCreatorId());
            String username = user.getUserName();
            electionProcessor.sendMailsToPendingVoters(election, username);
        }
    }
}

