package at.ac.tuwien.sepr.groupphase.backend.service;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.exception.NotFoundException;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;

import java.util.List;

public interface ElectionService {

    /**
     * Returns Election with corresponding Id.
     *
     * @param id identifier of the election
     * @return the corresponding election as DTO
     */
    ElectionResponseDto getElectionById(long id) throws NotFoundException;

    /**
     * Creates an election.
     *
     * @param toCreate the content of the election
     * @return the successfully created election
     */
    ElectionResponseDto createElection(ElectionCreateDto toCreate) throws ValidationListException;

    /**
     * Returns a list of all elections.
     *
     * @return a list of all elections
     */
    List<ElectionResponseDto> getAllElections();


    /**
     * Updates Election with corresponding Id.
     *
     * @param id identifier of the election
     * @param toUpdate conent of election to update
     * @return the corresponding election as Dto
     */
    ElectionResponseDto updateElection(long id, ElectionCreateDto toUpdate) throws NotFoundException, ValidationListException;

}
