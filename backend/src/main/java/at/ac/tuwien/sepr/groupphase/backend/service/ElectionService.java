package at.ac.tuwien.sepr.groupphase.backend.service;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionContextDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionUpdateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.ElectionMailPreviewDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.result.ElectionResultsDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionResultsRequestDto;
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
    ElectionContextDto getElectionById(long id, String creatorEmail) throws NotFoundException;

    /**
     * Creates an election.
     *
     * @param toCreate the content of the election
     * @return the successfully created election
     */
    ElectionResponseDto createElection(ElectionCreateDto toCreate, String creatorEmail) throws ValidationListException;

    /**
     * Returns a list of all elections of one creator.
     *
     * @return a list of all elections
     */
    List<ElectionContextDto> getElectionsByCreator(String creatorEmail);

    /**
     * Updates Election with corresponding Id.
     *
     * @param id identifier of the election
     * @param toUpdate content of election to update
     * @return the corresponding election as Dto
     */
    ElectionResponseDto updateElection(long id, ElectionUpdateDto toUpdate, String creatorEmail) throws NotFoundException, ValidationListException;

    /**
     * Returns the final results.
     *
     * @param electionResultsRequestDto content of the election to be decrypted
     * @return the decrypted tally with results
     */
    ElectionResultsDto getElectionResults(ElectionResultsRequestDto electionResultsRequestDto, String creatorEmail) throws NotFoundException, ValidationException;

    /**
     * Deletes an election and all associated data.
     *
     * @param id identifier of the election
     */
    void deleteElection(long id, String creatorEmail) throws NotFoundException, ValidationListException;

    /**
     * Get a preview of the Mail that will be sent to the voters.
     *
     * @param customMailText The custom Text included in the mail
     * @param creatorMail mail of creator
     * @return a preview of the Mail
     */
    ElectionMailPreviewDto getElectionMailPreview(String customMailText, String creatorMail);
}
