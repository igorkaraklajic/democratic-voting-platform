package at.ac.tuwien.sepr.groupphase.backend.endpoint.exceptionhandler;

import at.ac.tuwien.sepr.groupphase.backend.exception.BackendErrorCodes;
import at.ac.tuwien.sepr.groupphase.backend.exception.DuplicateEmailException;
import at.ac.tuwien.sepr.groupphase.backend.exception.NotFoundException;
import at.ac.tuwien.sepr.groupphase.backend.exception.PasswordPolicyViolationException;
import jakarta.validation.ValidationException;

import at.ac.tuwien.sepr.groupphase.backend.dto.ValidationErrorRestDto;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.lang.invoke.MethodHandles;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Register all your Java exceptions here to map them into meaningful HTTP exceptions.
 * If you have special cases which are only important for specific endpoints, use ResponseStatusExceptions
 * https://www.baeldung.com/exception-handling-for-rest-with-spring#responsestatusexception
 */
@ControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Use the @ExceptionHandler annotation to write handler for custom exceptions.
     */
    @ExceptionHandler(value = {NotFoundException.class})
    protected ResponseEntity<Object> handleNotFound(RuntimeException ex, WebRequest request) {
        log.warn("Returning 404 Not Found: {}", ex.getMessage());
        return handleExceptionInternal(ex, Map.of("message", ex.getMessage()), new HttpHeaders(), HttpStatus.NOT_FOUND, request);
    }

    @ExceptionHandler(value = {DuplicateEmailException.class})
    protected ResponseEntity<Object> handleDuplicateEmail(DuplicateEmailException ex, WebRequest request) {
        log.warn("Returning 409 Conflict for duplicate e-mail: {}", ex.getMessage());
        return handleExceptionInternal(ex, Map.of("errors", List.of(ex.getMessage())), new HttpHeaders(), HttpStatus.CONFLICT, request);
    }

    @ExceptionHandler(value = {PasswordPolicyViolationException.class})
    protected ResponseEntity<Object> handlePasswordPolicyViolation(PasswordPolicyViolationException ex, WebRequest request) {
        log.warn("Returning 400 Bad Request for password policy violation with {} errors", ex.getErrors().size());
        return handleExceptionInternal(ex, Map.of("errors", ex.getErrors()), new HttpHeaders(), HttpStatus.BAD_REQUEST, request);
    }

    @ExceptionHandler(value = {BadCredentialsException.class})
    protected ResponseEntity<Object> handleBadCredentials(BadCredentialsException ex, WebRequest request) {
        log.warn("Returning 401 Unauthorized for rejected authentication attempt: {}", ex.getMessage());
        return handleExceptionInternal(ex, Map.of("message", ex.getMessage()), new HttpHeaders(), HttpStatus.UNAUTHORIZED, request);
    }

    @ExceptionHandler(value = {ValidationException.class})
    protected ResponseEntity<Object> handleValidationException(ValidationException ex, WebRequest request) {
        log.warn("Returning 400 Bad Request for validation exception: {}", ex.getMessage());
        return handleExceptionInternal(ex, Map.of("errors", List.of(ex.getMessage())), new HttpHeaders(), HttpStatus.BAD_REQUEST, request);
    }


    /**
     * Handles {@link ValidationListException} by returning a 400 Bad Request response.
     *
     * @param e the validation exception
     * @return a {@link ValidationErrorRestDto} containing validation error details
     */
    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ResponseBody
    public ValidationErrorRestDto handleValidationException(ValidationListException e) {
        List<String> errors = e.errors() == null ? List.of() : e.errors();
        log.warn("Returning 400 Bad Request for validation list exception: summary={}, errors={}", e.summary(), errors.size());
        return new ValidationErrorRestDto(e.summary(), e.errors());
    }

    @ExceptionHandler(value = {DataIntegrityViolationException.class})
    protected ResponseEntity<Object> handleDataIntegrity(DataIntegrityViolationException ex, WebRequest request) {
        log.error("Returning 400 Bad Request after database integrity violation", ex);
        return handleExceptionInternal(ex, Map.of("errors", List.of(BackendErrorCodes.DATABASE_CONSTRAINT)), new HttpHeaders(), HttpStatus.BAD_REQUEST, request);
    }


    /**
     * Override methods from ResponseEntityExceptionHandler to send a customized HTTP response for a know exception
     * from e.g. Spring
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
        HttpHeaders headers,
        HttpStatusCode status, WebRequest request) {
        List<String> errors = ex.getBindingResult()
            .getFieldErrors()
            .stream()
            .map(err -> err.getDefaultMessage())
            .collect(Collectors.toList());

        log.warn("Returning {} for invalid request body with {} field errors", status.value(), errors.size());
        ValidationErrorRestDto dto = new ValidationErrorRestDto(BackendErrorCodes.VALIDATION_FAILED, errors);
        return new ResponseEntity<>(dto, headers, status);
    }
}
