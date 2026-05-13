package at.ac.tuwien.sepr.groupphase.backend.exception;

import java.util.List;

public class PasswordPolicyViolationException extends RuntimeException {

    private final List<String> errors;

    public PasswordPolicyViolationException(List<String> errors) {
        super("Password does not satisfy the password policy");
        this.errors = List.copyOf(errors);
    }

    public List<String> getErrors() {
        return errors;
    }
}
