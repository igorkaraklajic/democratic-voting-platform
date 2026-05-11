package at.ac.tuwien.sepr.groupphase.backend.service;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResponseDto;

import java.util.List;

public interface ElectionService {

    /**
     * Returns Election with corresponding Id.
     *
     * @param id identifier of the election
     * @return the corresponding election as DTO
     */
    ElectionResponseDto getElectionById(long id);

    /**
     * Creates an election.
     *
     * @param toCreate the content of the election
     * @return the successfully created election
     */
    ElectionResponseDto createElection(ElectionCreateDto toCreate);

    /**
     * Returns a list of all elections.
     *
     * @return a list of all elections
     */
    List<ElectionResponseDto> getAllElections();


}
