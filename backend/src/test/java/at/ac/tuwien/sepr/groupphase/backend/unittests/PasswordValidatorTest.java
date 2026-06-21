package at.ac.tuwien.sepr.groupphase.backend.unittests;

import at.ac.tuwien.sepr.groupphase.backend.exception.PasswordPolicyViolationException;
import at.ac.tuwien.sepr.groupphase.backend.service.PasswordValidator;
import at.ac.tuwien.sepr.groupphase.backend.service.impl.PasswordValidatorImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PasswordValidatorTest {

    private PasswordValidator passwordValidator;
    private static final String VALID_EMAIL = "john.doe@example.com";

    @BeforeEach
    public void setUp() {
        this.passwordValidator = new PasswordValidatorImpl();
    }

    // ----- valid path -----

    @Test
    public void givenPerfectlyValidPassword_whenValidate_thenNoExceptionThrown() {
        assertDoesNotThrow(() ->
            passwordValidator.validatePassword(VALID_EMAIL, "HsjGns7F53hj!k")
        );
    }

    @Test
    public void givenPasswordAtMaxLength_whenValidate_thenNoExceptionThrown() {
        //64 chars
        String alternatingSequence = "ab".repeat(30);
        String longPassword = "A1!$" + alternatingSequence;
        assertDoesNotThrow(() ->
            passwordValidator.validatePassword(VALID_EMAIL, longPassword)
        );
    }

    // ----- validation violations  -----

    @Test
    public void givenPasswordTooShort_whenValidate_thenThrowsPasswordPolicyViolationException() {
        PasswordPolicyViolationException exception = assertThrows(PasswordPolicyViolationException.class, () ->
            passwordValidator.validatePassword(VALID_EMAIL, "Ab1!bbbbbbb")
        );
        assertTrue(exception.getErrors().stream().anyMatch(err -> err.contains("length")));
    }

    @Test
    public void givenPasswordTooLong_whenValidate_thenThrowsPasswordPolicyViolationException() {
        // 65 chars (Maximum is 64)
        String tooLongPassword = "A1!" + "a".repeat(62);
        assertThrows(PasswordPolicyViolationException.class, () ->
            passwordValidator.validatePassword(VALID_EMAIL, tooLongPassword)
        );
    }

    @Test
    public void givenPasswordMissingUppercase_whenValidate_thenThrowsPasswordPolicyViolationException() {
        assertThrows(PasswordPolicyViolationException.class, () ->
            passwordValidator.validatePassword(VALID_EMAIL, "securepass123!")
        );
    }

    @Test
    public void givenPasswordMissingLowercase_whenValidate_thenThrowsPasswordPolicyViolationException() {
        assertThrows(PasswordPolicyViolationException.class, () ->
            passwordValidator.validatePassword(VALID_EMAIL, "SECUREPASS123!")
        );
    }

    @Test
    public void givenPasswordMissingDigit_whenValidate_thenThrowsPasswordPolicyViolationException() {
        assertThrows(PasswordPolicyViolationException.class, () ->
            passwordValidator.validatePassword(VALID_EMAIL, "SecurePassword!")
        );
    }

    @Test
    public void givenPasswordMissingSpecialChar_whenValidate_thenThrowsPasswordPolicyViolationException() {
        assertThrows(PasswordPolicyViolationException.class, () ->
            passwordValidator.validatePassword(VALID_EMAIL, "SecurePassword123")
        );
    }


    @Test
    public void givenPasswordWithAlphabeticalSequence_whenValidate_thenThrowsPasswordPolicyViolationException() {
        assertThrows(PasswordPolicyViolationException.class, () ->
            passwordValidator.validatePassword(VALID_EMAIL, "Secureabc123!")
        );
    }

    @Test
    public void givenPasswordWithNumericalSequence_whenValidate_thenThrowsPasswordPolicyViolationException() {
        assertThrows(PasswordPolicyViolationException.class, () ->
            passwordValidator.validatePassword(VALID_EMAIL, "SecurePass123!")
        );
    }

    @Test
    public void givenPasswordWithQwertySequence_whenValidate_thenThrowsPasswordPolicyViolationException() {
        assertThrows(PasswordPolicyViolationException.class, () ->
            passwordValidator.validatePassword(VALID_EMAIL, "Secureqwe890!")
        );
    }

    @Test
    public void givenPasswordWithRepeatedCharacters_whenValidate_thenThrowsPasswordPolicyViolationException() {
        assertThrows(PasswordPolicyViolationException.class, () ->
            passwordValidator.validatePassword(VALID_EMAIL, "Secuuraaa123!")
        );
    }

    // ----- pw same as email

    @Test
    public void givenPasswordContainsFullEmail_whenValidate_thenThrowsPasswordPolicyViolationException() {
        assertThrows(PasswordPolicyViolationException.class, () ->
            passwordValidator.validatePassword("test@example.com", "Safe!test@example.com")
        );
    }

    @Test
    public void givenPasswordContainsEmailLocalPart_whenValidate_thenThrowsPasswordPolicyViolationException() {
        assertThrows(PasswordPolicyViolationException.class, () ->
            passwordValidator.validatePassword("john.doe@example.com", "Securejohn123!")
        );
    }

    @Test
    public void givenPasswordContainsEmailToken_whenValidate_thenThrowsPasswordPolicyViolationException() {
        assertThrows(PasswordPolicyViolationException.class, () ->
            passwordValidator.validatePassword("john.doe@example.com", "Secure123!doe")
        );
    }
}