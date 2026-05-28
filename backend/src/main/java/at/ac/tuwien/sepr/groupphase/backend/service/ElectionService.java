package at.ac.tuwien.sepr.groupphase.backend.service;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionContextDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.result.ElectionResultsDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionDecryptDto;
import at.ac.tuwien.sepr.groupphase.backend.exception.NotFoundException;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import jakarta.validation.ValidationException;
import java.util.List;

public interface ElectionService {

    /**
     * Returns Election with corresponding Id.
     *
     * @param id identifier of the election
     * @return the corresponding election as DTO
     */
    ElectionContextDto getElectionById(long id) throws NotFoundException;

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
    List<ElectionContextDto> getAllElections();

    /**
     * Updates Election with corresponding Id.
     *
     * @param id identifier of the election
     * @param toUpdate content of election to update
     * @return the corresponding election as Dto
     */
    ElectionResponseDto updateElection(long id, ElectionCreateDto toUpdate) throws NotFoundException, ValidationListException;

    /**
     * Returns the final results.
     *
     * @param electionDecryptDto content of the election to be decrypted
     * @return the decrypted tally with results
     */
    ElectionResultsDto getElectionResults(ElectionDecryptDto electionDecryptDto) throws NotFoundException, ValidationException;

    /**
     * Deletes an election and all associated data.
     *
     * @param id identifier of the election
     */
    void deleteElection(long id) throws NotFoundException, ValidationListException;
}
