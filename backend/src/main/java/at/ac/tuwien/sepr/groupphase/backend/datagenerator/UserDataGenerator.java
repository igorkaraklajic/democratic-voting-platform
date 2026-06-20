package at.ac.tuwien.sepr.groupphase.backend.datagenerator;

import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.repository.UserRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.PasswordValidationService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Generates a development account only while the generateData profile is active.
 * This profile is intended for local development and QA containers, never for production.
 */
@Profile("generateData")
@Component
public class UserDataGenerator {

    private static final Logger log = LoggerFactory.getLogger(UserDataGenerator.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordValidationService passwordValidationService;
    private final String generatedUserEmail;
    private final String generatedUserPassword;
    private final String generatedUserName;

    public UserDataGenerator(UserRepository userRepository,
                             PasswordEncoder passwordEncoder,
                             PasswordValidationService passwordValidationService,
                             @Value("${dev-data.generated-user.email:admin@email.com}") String generatedUserEmail,
                             @Value("${dev-data.generated-user.email:VoteFlowTeam}") String generatedUserName,
                             @Value("${dev-data.generated-user.password:VoteFlow9!Safe}") String generatedUserPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordValidationService = passwordValidationService;
        this.generatedUserEmail = generatedUserEmail;
        this.generatedUserName = generatedUserName;
        this.generatedUserPassword = generatedUserPassword;
    }

    @PostConstruct
    private void generateUser() {
        log.trace("generateUser()");

        if (userRepository.existsByEmailIgnoreCase(generatedUserEmail)) {
            log.debug("Development user already exists: {}", generatedUserEmail);
        } else {
            passwordValidationService.validatePassword(generatedUserEmail, generatedUserPassword);
            ApplicationUser applicationUser = new ApplicationUser(generatedUserEmail, generatedUserName, passwordEncoder.encode(generatedUserPassword));
            applicationUser.setEnabled(true);
            applicationUser.setFailedLoginAttempts(0);
            userRepository.save(applicationUser);
            log.info("Generated development user {}", generatedUserEmail);
        }

        String secondUserEmail = "test@email.com";
        String secondUserName = "TestName";
        String secondUserPassword = "VoteFlow9!Safer";

        if (userRepository.existsByEmailIgnoreCase(secondUserEmail)) {
            log.debug("Second development user already exists: {}", secondUserEmail);
        } else {
            passwordValidationService.validatePassword(secondUserEmail, secondUserPassword);
            ApplicationUser secondUser = new ApplicationUser(secondUserEmail, secondUserName, passwordEncoder.encode(secondUserPassword));
            secondUser.setEnabled(true);
            secondUser.setFailedLoginAttempts(0);
            userRepository.save(secondUser);
            log.info("Generated second development user {}", secondUserEmail);
        }

    }
}
