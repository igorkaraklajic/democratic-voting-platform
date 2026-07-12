package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.dto.create.TransferCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.UserRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.EmailService;
import at.ac.tuwien.sepr.groupphase.backend.service.EmailService.CustomEmailRequest;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.ArrayList;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ElectionProcessor {

    private static final Logger log = LoggerFactory.getLogger(ElectionProcessor.class);
    private final ElectionRepository electionRepository;
    private final EmailService emailService;
    private final UserRepository userRepository;

    public ElectionProcessor(ElectionRepository electionRepository, EmailService emailService, UserRepository userRepository) {
        this.electionRepository = electionRepository;
        this.emailService = emailService;
        this.userRepository = userRepository;
    }

    @Transactional
    public void startSingleElection(long electionId) {
        log.trace("startSingleElection(electionId={})", electionId);

        Election election = electionRepository.getReferenceById(electionId);
        election.setStatus(ElectionStatus.ACTIVE);
        sendMailsToPendingVoters(election);
        electionRepository.save(election);

        log.info("Started election id={}", electionId);
    }

    @Transactional
    public void sendMailsToPendingVoters(Election election) {
        log.trace("sendMailsToPendingVoters(electionId={})", election.getId());

        List<Voter> voterList = election.getVoters();
        ApplicationUser creator = userRepository.getReferenceById(election.getCreatorId());
        List<TransferCreateDto> transfers = Optional.ofNullable(election.getTransfers()).orElseGet(List::of);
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

        Map<String, Voter> votersByEmail = voterList.stream()
                                                     .collect(Collectors.toMap(Voter::getEmail, v -> v, (a, b) -> a));

        Map<Voter, List<Voter>> voteTransfers = clearedTransfers.entrySet()
                                                                .stream()
                                                                .collect(Collectors.toMap(
                                                                    Map.Entry::getKey,
                                                                    entry -> entry.getValue()
                                                                                  .stream()
                                                                                  .map(votersByEmail::get)
                                                                                  .filter(Objects::nonNull)
                                                                                  .toList()
                                                                ));

        Map<String, Voter> emailToVoterMap = voteTransfers.entrySet()
                                                          .stream()
                                                          .flatMap(entry -> entry.getValue()
                                                                                                     .stream()
                                                                                                     .map(voter -> Map.entry(voter.getEmail(), entry.getKey())))
                                                          .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (existing, replacement) -> existing));


        List<CustomEmailRequest> mails = new ArrayList<>();
        for (Voter voter : voterList) {
            if (!voter.getStatus().equals(VoterStatus.PENDING)) {
                continue;
            }
            if (voteTransfers.containsKey(voter)) {
                mails.add(new CustomEmailRequest(voter, election.getTitle(), election.getCustomMail(),
                    voteTransfers.get(voter), false, creator));
            } else {
                Voter keyVoter = emailToVoterMap.get(voter.getEmail());
                mails.add(new CustomEmailRequest(voter, election.getTitle(), election.getCustomMail(),
                    List.of(keyVoter), true, creator));
            }
        }
        try {
            emailService.sendCustomEmails(mails);
            log.info("Sent {} invitation mails for election id={}", mails.size(), election.getId());
        } catch (Exception e) {
            // Self-hosted/dev deployments may run without working SMTP. Voter fingerprints are already
            // persisted, so the election must still start even if invitation mails cannot be delivered.
            log.error("Failed to send {} invitation mails for election id={}; election still started",
                mails.size(), election.getId(), e);
        }
    }

    @Transactional
    public void stopSingleElection(long electionId) {
        log.trace("stopSingleElection(electionId={})", electionId);

        Election election = electionRepository.getReferenceById(electionId);
        election.setStatus(ElectionStatus.CLOSED);
        electionRepository.save(election);

        log.info("Stopped election id={}", electionId);
    }

    private List<String> getTransferredEmails(Voter voter, List<TransferCreateDto> transfers) {
        return transfers.stream()
                        .filter(transfer -> transfer.to().equals(voter.getEmail()))
                        .map(TransferCreateDto::from)
                        .toList();
    }
}
