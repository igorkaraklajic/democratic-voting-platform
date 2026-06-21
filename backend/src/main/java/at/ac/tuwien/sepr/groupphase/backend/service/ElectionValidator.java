package at.ac.tuwien.sepr.groupphase.backend.service;

import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionUpdateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;

/**
 * Validator interface for managing the integrity and correctness of election data.
 */
public interface ElectionValidator {

    /**
     * Validates the given DTO before creating a new election.
     * Checks all structural, logic, and content boundaries for common fields.
     *
     * @param dto the data transfer object containing creation data
     * @throws ValidationListException if the DTO is null or any validation rules are violated
     */
    void validateForCreate(ElectionCreateDto dto) throws ValidationListException;

    /**
     * Validates the given DTO before updating an existing election.
     *
     * @param dto the data transfer object containing update data
     * @throws ValidationListException if the DTO is null or any validation rules are violated
     */
    void validateForUpdate(ElectionUpdateDto dto) throws ValidationListException;

    /**
     * Checks if the given election entity is in a valid state to be deleted.
     *
     * @param election the election entity to verify
     * @throws ValidationListException if the election is currently active or invalid for removal
     */
    void validateDelete(Election election) throws ValidationListException;
}