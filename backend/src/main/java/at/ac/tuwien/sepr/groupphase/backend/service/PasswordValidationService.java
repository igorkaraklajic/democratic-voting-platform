package at.ac.tuwien.sepr.groupphase.backend.service;

import at.ac.tuwien.sepr.groupphase.backend.exception.PasswordPolicyViolationException;

public interface PasswordValidationService {

    /**
     * Validates a raw password against the backend password policy.
     *
     * @param email account e-mail used to reject user-identifying password parts
     * @param password raw password
     * @throws PasswordPolicyViolationException if the password violates one or more policy rules
     */
    void validatePassword(String email, String password);
}
