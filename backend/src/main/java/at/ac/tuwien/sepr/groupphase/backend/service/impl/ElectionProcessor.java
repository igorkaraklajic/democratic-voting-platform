package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.dto.create.TransferCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.UserRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.VoterRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.ArrayList;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ElectionProcessor {

    private static final Logger log = LoggerFactory.getLogger(ElectionProcessor.class);
    private final ElectionRepository electionRepository;
    private final EmailService emailService;
    private final VoterRepository voterRepository;
    private final UserRepository userRepository;

    public ElectionProcessor(ElectionRepository electionRepository, EmailService emailService, VoterRepository voterRepository, UserRepository userRepository) {
        this.electionRepository = electionRepository;
        this.emailService = emailService;
        this.voterRepository = voterRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void startSingleElection(long electionId) {
        log.info("startSingleElection({})", electionId);
        Election election = electionRepository.getReferenceById(electionId);
        election.setStatus(ElectionStatus.ACTIVE);
        ApplicationUser creator = userRepository.getReferenceById(election.getCreatorId());
        sendMailsToPendingVoters(election, creator.getUserName());
        electionRepository.save(election);
    }

    @Transactional
    public void sendMailsToPendingVoters(Election election, String username) {
        List<Voter> voterList = election.getVoters();
        List<TransferCreateDto> transfers = election.getTransfers();
        log.trace("transfers: ({})", transfers);
        Map<Voter, List<String>> votingMap = voterList.stream()
                                                      .collect(Collectors.toMap(
                                                          voter -> voter,
                                                          voter -> getTransferredEmails(voter, transfers)));

        Set<String> transferredEmailsSet = votingMap.values()
                                                 .stream()
                                                 .flatMap(List::stream)
                                                 .collect(Collectors.toSet());

        Map<Voter, List<String>> clearedTransfers = votingMap.entrySet()
                                                             .stream()
                                                             .filter(entry -> !transferredEmailsSet.contains(entry.getKey().getEmail()))
                                                             .collect(Collectors.toMap(
                                                                 Map.Entry::getKey,
                                                                 Map.Entry::getValue
                                                             ));

        Map<Voter, List<Voter>> voteTransfers = clearedTransfers.entrySet()
                                                                .stream()
                                                                .collect(Collectors.toMap(
                                                                    Map.Entry::getKey,
                                                                    entry -> entry.getValue()
                                                                                                         .stream()
                                                                                                         .map(voterRepository::findVoterByEmail)
                                                                                                         .filter(Optional::isPresent)
                                                                                                         .map(Optional::get)
                                                                                                         .toList()
                                                                ));

        Map<String, Voter> emailToVoterMap = voteTransfers.entrySet()
                                                          .stream()
                                                          .flatMap(entry -> entry.getValue()
                                                                                                     .stream()
                                                                                                     .map(voter -> Map.entry(voter.getEmail(), entry.getKey())))
                                                          .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (existing, replacement) -> existing));


        for (Voter voter : voterList) {
            if (voter.getStatus().equals(VoterStatus.PENDING)) {
                if (voteTransfers.containsKey(voter)) {
                    emailService.sendCustomEmail(voter, election.getTitle(), election.getCustomMail(), username, voteTransfers.get(voter), Boolean.FALSE);
                } else {
                    Voter keyVoter = emailToVoterMap.get(voter.getEmail());
                    emailService.sendCustomEmail(voter, election.getTitle(), election.getCustomMail(), username, List.of(keyVoter), Boolean.TRUE);
                }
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

    private List<String> getTransferredEmails(Voter voter, List<TransferCreateDto> transfers) {
        return transfers.stream()
                        .filter(transfer -> transfer.to().equals(voter.getEmail()))
                        .map(TransferCreateDto::from)
                        .toList();
    }
}
