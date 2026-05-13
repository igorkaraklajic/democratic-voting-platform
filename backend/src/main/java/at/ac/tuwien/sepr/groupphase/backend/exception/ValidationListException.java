package at.ac.tuwien.sepr.groupphase.backend.exception;

import java.util.List;

/**
 * Exception that signals, that data,
 * that came from outside the backend, is invalid.
 * The data violates some invariant constraint
 * (rather than one, that is imposed by the current data in the system).
 * Contains a list of all validations that failed when validating the piece of data in question.
 */
public class ValidationListException extends ErrorListException {

    /**
     * Constructs a ValidationException with a list of strings.
     *
     * @param messageSummary summary message of the errors
     * @param errors         list of the occurred errors
     */
    public ValidationListException(String messageSummary, List<String> errors) {
        super("Failed validations", messageSummary, errors);
    }
}