package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.exception.PasswordPolicyViolationException;
import at.ac.tuwien.sepr.groupphase.backend.service.PasswordValidationService;
import org.passay.CharacterRule;
import org.passay.EnglishCharacterData;
import org.passay.EnglishSequenceData;
import org.passay.IllegalSequenceRule;
import org.passay.LengthRule;
import org.passay.PasswordData;
import org.passay.PasswordValidator;
import org.passay.RepeatCharacterRegexRule;
import org.passay.RuleResult;
import org.passay.UsernameRule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class PasswordValidationServiceImpl implements PasswordValidationService {

    private static final Logger log = LoggerFactory.getLogger(PasswordValidationService.class);
    private static final int MIN_LENGTH = 12;
    private static final int MAX_LENGTH = 64;
    private static final int MIN_CHARACTER_OCCURRENCES = 1;
    private static final int ILLEGAL_SEQUENCE_LENGTH = 3;
    private static final int REPEATED_CHARACTER_LENGTH = 3;
    private static final int MIN_USERNAME_TOKEN_LENGTH = 3;

    private final PasswordValidator passwordValidator;
    private final PasswordValidator usernameValidator;

    public PasswordValidationServiceImpl() {
        passwordValidator = new PasswordValidator(List.of(
            new LengthRule(MIN_LENGTH, MAX_LENGTH),
            new CharacterRule(EnglishCharacterData.UpperCase, MIN_CHARACTER_OCCURRENCES),
            new CharacterRule(EnglishCharacterData.LowerCase, MIN_CHARACTER_OCCURRENCES),
            new CharacterRule(EnglishCharacterData.Digit, MIN_CHARACTER_OCCURRENCES),
            new CharacterRule(EnglishCharacterData.Special, MIN_CHARACTER_OCCURRENCES),
            new IllegalSequenceRule(EnglishSequenceData.Alphabetical, ILLEGAL_SEQUENCE_LENGTH, false),
            new IllegalSequenceRule(EnglishSequenceData.Numerical, ILLEGAL_SEQUENCE_LENGTH, false),
            new IllegalSequenceRule(EnglishSequenceData.USQwerty, ILLEGAL_SEQUENCE_LENGTH, false),
            new RepeatCharacterRegexRule(REPEATED_CHARACTER_LENGTH)
        ));
        usernameValidator = new PasswordValidator(List.of(new UsernameRule(true, true)));
    }

    @Override
    public void validatePassword(String email, String password) {
        log.trace("validatePassword(email={}, passwordPresent={})", email, password != null && !password.isBlank());

        List<String> errors = new ArrayList<>();
        PasswordData passwordData = new PasswordData(password);
        RuleResult passwordResult = passwordValidator.validate(passwordData);
        if (!passwordResult.isValid()) {
            errors.addAll(passwordValidator.getMessages(passwordResult));
        }

        errors.addAll(validateAgainstEmailParts(email, password));

        if (!errors.isEmpty()) {
            log.warn("Password policy validation failed for email={} with {} errors", email, errors.size());
            throw new PasswordPolicyViolationException(errors);
        }
    }

    private List<String> validateAgainstEmailParts(String email, String password) {
        log.trace("validateAgainstEmailParts(email={})", email);

        Set<String> emailParts = extractEmailParts(email);
        List<String> errors = new ArrayList<>();
        for (String emailPart : emailParts) {
            PasswordData passwordData = new PasswordData(emailPart, password);
            RuleResult usernameResult = usernameValidator.validate(passwordData);
            if (!usernameResult.isValid()) {
                errors.addAll(usernameValidator.getMessages(usernameResult));
            }
        }
        return errors;
    }

    private Set<String> extractEmailParts(String email) {
        log.trace("extractEmailParts(email={})", email);

        Set<String> emailParts = new LinkedHashSet<>();
        if (email == null || email.isBlank()) {
            return emailParts;
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        emailParts.add(normalizedEmail);

        int atIndex = normalizedEmail.indexOf('@');
        if (atIndex > 0) {
            emailParts.add(normalizedEmail.substring(0, atIndex));
        }

        for (String emailPart : normalizedEmail.split("[^a-z0-9]+")) {
            if (emailPart.length() >= MIN_USERNAME_TOKEN_LENGTH) {
                emailParts.add(emailPart);
            }
        }
        return emailParts;
    }
}
