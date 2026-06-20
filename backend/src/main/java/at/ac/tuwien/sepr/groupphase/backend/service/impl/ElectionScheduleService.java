package at.ac.tuwien.sepr.groupphase.backend.service.impl;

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

    public ElectionScheduleService(ElectionRepository electionRepository,
                                   ElectionProcessor electionProcessor, UserRepository userRepository) {
        this.electionRepository = electionRepository;
        this.electionProcessor = electionProcessor;
    }

    @Scheduled(fixedRate = 600, initialDelay = 0) //every minute
    public void updateElectionStatus() {
        log.trace("updateElectionStatus()");

        stopElections();
        startElections();
        resendMails();
    }

    private void stopElections() {
        log.trace("stopElections()");

        List<Election> toStopList = electionRepository.getElectionsToStop();
        log.debug("Found {} elections to stop", toStopList.size());
        for (Election election : toStopList) {
            try {
                electionProcessor.stopSingleElection(election.getId());
            } catch (Exception ex) {
                log.error("Could not stop election id={}", election.getId(), ex);
            }
        }
    }

    private void startElections() {
        log.trace("startElections()");

        List<Election> toStartList = electionRepository.getElectionsToStart();
        log.debug("Found {} elections to start", toStartList.size());
        for (Election election : toStartList) {
            try {
                electionProcessor.startSingleElection(election.getId());
            } catch (Exception ex) {
                log.error("Could not start election id={}", election.getId(), ex);
            }
        }
    }

    private void resendMails() {
        log.trace("resendMails()");

        List<Election> electionsWithPendingVoters = electionRepository.getActiveElectionsWithPendingVoters();
        log.debug("Found {} active elections with pending voters", electionsWithPendingVoters.size());
        for (Election election : electionsWithPendingVoters) {
            try {
                electionProcessor.sendMailsToPendingVoters(election);
            } catch (Exception ex) {
                log.error("Could not resend pending voter mails for election id={}", election.getId(), ex);
            }
        }
    }
}