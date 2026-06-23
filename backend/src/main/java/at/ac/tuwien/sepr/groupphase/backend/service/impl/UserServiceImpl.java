package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.config.properties.SecurityProperties;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.ChangeUserNameDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserChangePasswordDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserConfirmCodeDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserLoginDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserRegistrationDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserRegistrationResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserResendCodeDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.entity.VerificationCode;
import at.ac.tuwien.sepr.groupphase.backend.exception.BackendErrorCodes;
import at.ac.tuwien.sepr.groupphase.backend.exception.DuplicateEmailException;
import at.ac.tuwien.sepr.groupphase.backend.exception.NotFoundException;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.VerificationCodeRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.EmailService;
import at.ac.tuwien.sepr.groupphase.backend.service.PasswordValidator;
import at.ac.tuwien.sepr.groupphase.backend.repository.UserRepository;
import at.ac.tuwien.sepr.groupphase.backend.security.JwtTokenizer;
import at.ac.tuwien.sepr.groupphase.backend.service.UserService;
import org.springframework.dao.DataIntegrityViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserRepository userRepository;
    private final ElectionRepository electionRepository;
    private final VerificationCodeRepository verificationCodeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenizer jwtTokenizer;
    private final PasswordValidator passwordValidator;
    private final SecurityProperties securityProperties;
    private final EmailService emailService;

    @Autowired
    public UserServiceImpl(EmailService emailService,
                           UserRepository userRepository,
                           ElectionRepository electionRepository,
                           VerificationCodeRepository verificationCodeRepository,
                           PasswordEncoder passwordEncoder,
                           JwtTokenizer jwtTokenizer,
                           PasswordValidator passwordValidator,
                           SecurityProperties securityProperties) {
        this.emailService = emailService;
        this.userRepository = userRepository;
        this.electionRepository = electionRepository;
        this.verificationCodeRepository = verificationCodeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenizer = jwtTokenizer;
        this.passwordValidator = passwordValidator;
        this.securityProperties = securityProperties;
    }

    @Override
    @Transactional
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        log.trace("loadUserByUsername(email={})", email);
        try {
            ApplicationUser applicationUser = findApplicationUserByEmail(email);

            List<GrantedAuthority> grantedAuthorities;
            grantedAuthorities = AuthorityUtils.createAuthorityList("ROLE_USER");

            boolean accountNonLocked = !isLocked(applicationUser);
            return new User(
                applicationUser.getEmail(),
                applicationUser.getPassword(),
                isEnabled(applicationUser),
                true,
                true,
                accountNonLocked,
                grantedAuthorities
            );
        } catch (NotFoundException e) {
            throw new UsernameNotFoundException(e.getMessage(), e);
        }
    }

    @Override
    public ApplicationUser findApplicationUserByEmail(String email) {
        log.trace("findApplicationUserByEmail(email={})", email);
        return userRepository.findByEmailIgnoreCase(normalizeEmail(email))
            .orElseThrow(() -> new NotFoundException(BackendErrorCodes.USER_NOT_FOUND));
    }

    @Override
    public String login(UserLoginDto userLoginDto) {
        ApplicationUser applicationUser = userRepository.findByEmailIgnoreCase(normalizeEmail(userLoginDto.getEmail()))
            .orElseThrow(() -> new BadCredentialsException(BackendErrorCodes.CREDENTIALS_INCORRECT));
        log.trace("login(email={})", applicationUser.getEmail());
        if (!isEnabled(applicationUser)) {
            log.warn("Rejected login for disabled account {}", applicationUser.getEmail());
            throw new BadCredentialsException(BackendErrorCodes.ACCOUNT_NOT_CONFIRMED);
        }

        if (isLocked(applicationUser)) {
            log.warn("Rejected login for locked account {}", applicationUser.getEmail());
            throw new BadCredentialsException(BackendErrorCodes.CREDENTIALS_INCORRECT);
        }

        if (!passwordEncoder.matches(userLoginDto.getPassword(), applicationUser.getPassword())) {
            recordFailedLogin(applicationUser);
            throw new BadCredentialsException(BackendErrorCodes.CREDENTIALS_INCORRECT);
        }

        resetLoginAttempts(applicationUser);
        List<String> roles = AuthorityUtils.createAuthorityList("ROLE_USER")
            .stream()
            .map(GrantedAuthority::getAuthority)
            .toList();

        log.info("User logged in {}", applicationUser.getEmail());
        return jwtTokenizer.getAuthToken(applicationUser.getEmail(), roles);
    }

    @Override
    @Transactional
    public UserRegistrationResponseDto register(UserRegistrationDto userRegistrationDto) throws ValidationListException {
        String email = normalizeEmail(userRegistrationDto.email());
        log.trace("register(email={})", email);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.warn("Rejected duplicate registration for {}", email);
            throw new DuplicateEmailException(BackendErrorCodes.EMAIL_DUPLICATE);
        }

        passwordValidator.validatePassword(email, userRegistrationDto.password());

        String userName = userRegistrationDto.userName();

        if (userName == null || userName.isEmpty()) {
            log.warn("Validation failed: Provided username for {} was empty or null", email);
            List<String> errors = new ArrayList<>();
            errors.add(BackendErrorCodes.USERNAME_EMPTY);
            throw new ValidationListException(BackendErrorCodes.VALIDATION_FAILED, errors);
        }

        if (userName.length() > 20) {
            List<String> errors = new ArrayList<>();
            errors.add(BackendErrorCodes.USERNAME_TOO_LONG);
            throw new ValidationListException(BackendErrorCodes.VALIDATION_FAILED, errors);
        }

        if (userName.length() < 4) {
            List<String> errors = new ArrayList<>();
            errors.add(BackendErrorCodes.USERNAME_TOO_SHORT);
            throw new ValidationListException(BackendErrorCodes.VALIDATION_FAILED, errors);
        }

        ApplicationUser applicationUser = new ApplicationUser(email, userName, passwordEncoder.encode(userRegistrationDto.password()));
        applicationUser.setEnabled(false);
        applicationUser.setFailedLoginAttempts(0);

        try {
            ApplicationUser savedUser = userRepository.saveAndFlush(applicationUser);

            VerificationCode code = new VerificationCode(generateVerificationCode(), applicationUser.getId(), OffsetDateTime.now().plusHours(1));
            verificationCodeRepository.save(code);
            try {
                emailService.sendAccountConfirmationMail(email, code);
                log.info("Registered account and sent confirmation e-mail to {}", savedUser.getEmail());
            } catch (Exception e) {
                // Self-hosted/dev deployments may run without working SMTP. The account and its
                // verification code are already persisted, so registration must still succeed even
                // if the confirmation mail cannot be delivered; the code can be resent or confirmed otherwise.
                log.error("Registered account but failed to send confirmation e-mail to {}", savedUser.getEmail(), e);
            }
            return new UserRegistrationResponseDto(savedUser.getId(), savedUser.getEmail(), savedUser.getUserName());
        } catch (DataIntegrityViolationException e) {
            log.warn("Rejected duplicate registration after database constraint violation for {}", email);
            throw new DuplicateEmailException(BackendErrorCodes.EMAIL_DUPLICATE);
        }
    }

    @Override
    @Transactional
    public void changePassword(UserChangePasswordDto changePwDto, String creatorEmail) throws ValidationListException {
        log.trace("changePassword(email={})", creatorEmail);

        if (!Objects.equals(creatorEmail, changePwDto.email())) {
            throw new ValidationListException(BackendErrorCodes.PASSWORD_WRONG_OWNER, new ArrayList<>());
        }

        ApplicationUser applicationUser = userRepository.findByEmailIgnoreCase(normalizeEmail(changePwDto.email()))
            .orElseThrow(() -> new ValidationListException(BackendErrorCodes.CREDENTIALS_INCORRECT, new ArrayList<>()));

        if (!isEnabled(applicationUser) || isLocked(applicationUser)) {
            throw new ValidationListException(BackendErrorCodes.CREDENTIALS_INCORRECT, new ArrayList<>());
        }

        if (!passwordEncoder.matches(changePwDto.oldPassword(), applicationUser.getPassword())) {
            throw new ValidationListException(BackendErrorCodes.CREDENTIALS_INCORRECT, new ArrayList<>());
        }

        passwordValidator.validatePassword(changePwDto.email(), changePwDto.newPassword());

        applicationUser.setPassword(passwordEncoder.encode(changePwDto.newPassword()));
        log.info("Password changed for {}", applicationUser.getEmail());
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto getUserName(String userMail) {
        log.trace("getUserName for user with email: {}", userMail);

        ApplicationUser applicationUser = userRepository.findByEmailIgnoreCase(normalizeEmail(userMail))
            .orElseThrow(() -> new UsernameNotFoundException(BackendErrorCodes.USER_NOT_FOUND));

        return new UserDto(
            applicationUser.getEmail(),
            applicationUser.getUserName()
        );
    }

    @Override
    @Transactional
    public UserDto changeUserName(ChangeUserNameDto changeUserNameDto, String userMail) throws ValidationListException {
        log.warn("changeUserName()");


        ApplicationUser applicationUser = userRepository.findByEmailIgnoreCase(normalizeEmail(userMail))
            .orElseThrow(() -> new ValidationListException(BackendErrorCodes.USER_NOT_FOUND, new ArrayList<>()));

        if (!isEnabled(applicationUser) || isLocked(applicationUser)) {
            log.warn("Failed username change attempt: User {} is either disabled or locked", userMail);
            throw new ValidationListException(BackendErrorCodes.ACCOUNT_NOT_ACTIVE, new ArrayList<>());
        }

        if (changeUserNameDto.userName() == null || changeUserNameDto.userName().isEmpty()) {
            log.warn("Validation failed: Provided username for {} was empty or null", userMail);
            List<String> errors = new ArrayList<>();
            errors.add(BackendErrorCodes.USERNAME_EMPTY);
            throw new ValidationListException(BackendErrorCodes.VALIDATION_FAILED, errors);
        }

        if (changeUserNameDto.userName().length() > 20) {
            List<String> errors = new ArrayList<>();
            errors.add(BackendErrorCodes.USERNAME_TOO_LONG);
            throw new ValidationListException(BackendErrorCodes.VALIDATION_FAILED, errors);
        }

        if (changeUserNameDto.userName().length() < 4) {
            List<String> errors = new ArrayList<>();
            errors.add(BackendErrorCodes.USERNAME_TOO_SHORT);
            throw new ValidationListException(BackendErrorCodes.VALIDATION_FAILED, errors);
        }

        applicationUser.setUserName(changeUserNameDto.userName());
        return new UserDto(
            applicationUser.getEmail(),
            applicationUser.getUserName()
        );
    }

    @Override
    @Transactional
    public void deleteAccount(String email) {
        ApplicationUser applicationUser = findApplicationUserByEmail(email);

        electionRepository.deleteAll(electionRepository.findByCreatorId(applicationUser.getId()));
        verificationCodeRepository.deleteByUserId(applicationUser.getId());
        userRepository.delete(applicationUser);
    }

    @Override
    @Transactional
    public UserRegistrationResponseDto confirmAccount(UserConfirmCodeDto userConfirmCodeDto) throws ValidationListException {
        log.trace("confirmAccount()");

        Optional<VerificationCode> optionalCodeEntity = verificationCodeRepository.findByCode(userConfirmCodeDto.code());

        if (optionalCodeEntity.isEmpty()) {
            ArrayList<String> list = new ArrayList<>();
            list.add(BackendErrorCodes.CODE_NOT_FOUND);
            throw new ValidationListException(BackendErrorCodes.VALIDATION_CODE_FAILED, list);
        }

        VerificationCode codeEntity = optionalCodeEntity.get();

        OffsetDateTime now = OffsetDateTime.now();
        if (codeEntity.getExpiryDate().isBefore(now)) {
            verificationCodeRepository.deleteByExpiryDateBefore(now);
            ArrayList<String> list = new ArrayList<>();
            list.add(BackendErrorCodes.CODE_EXPIRED);
            throw new ValidationListException(BackendErrorCodes.VALIDATION_CODE_FAILED, list);
        }

        ApplicationUser user = userRepository.getReferenceById(codeEntity.getUserId());

        if (isEnabled(user)) {
            verificationCodeRepository.deleteByUserId(user.getId());
            ArrayList<String> list = new ArrayList<>();
            list.add(BackendErrorCodes.ALREADY_VERIFIED);
            throw new ValidationListException(BackendErrorCodes.ALREADY_VERIFIED, list);
        }

        user.setEnabled(true);
        verificationCodeRepository.deleteByUserId(user.getId());

        log.info("Account confirmed for {}", user.getEmail());
        return new UserRegistrationResponseDto(user.getId(), user.getEmail(), user.getUserName());
    }

    @Transactional
    public UserRegistrationResponseDto resendCode(UserResendCodeDto userResendCodeDto) throws ValidationListException {
        log.trace("resendCode(email={})", userResendCodeDto);

        Optional<ApplicationUser> user = userRepository.findByEmailIgnoreCase(userResendCodeDto.email());

        if (user.isEmpty()) {
            throw new NotFoundException("User with this email not found");
        }

        ApplicationUser applicationUser = user.get();
        if (isEnabled(applicationUser)) {
            verificationCodeRepository.deleteByUserId(applicationUser.getId());
            ArrayList<String> list = new ArrayList<>();
            list.add(BackendErrorCodes.ALREADY_ACTIVATED);
            throw new ValidationListException(BackendErrorCodes.ALREADY_ACTIVATED, list);
        }

        verificationCodeRepository.deleteByUserId(applicationUser.getId());
        VerificationCode code = new VerificationCode(generateVerificationCode(), applicationUser.getId(), OffsetDateTime.now().plusHours(1));
        verificationCodeRepository.save(code);
        try {
            emailService.sendAccountConfirmationMail(applicationUser.getEmail(), code);
        } catch (Exception e) {
            log.error("Could not resend account confirmation e-mail to {}", applicationUser.getEmail(), e);
            ArrayList<String> list = new ArrayList<>();
            list.add(BackendErrorCodes.EMAIL_RESEND_FAILED);
            throw new ValidationListException(BackendErrorCodes.RESEND_FAILED, list);
        }
        log.info("Resent account confirmation e-mail to {}", applicationUser.getEmail());
        return new UserRegistrationResponseDto(applicationUser.getId(), applicationUser.getEmail(), applicationUser.getUserName());
    }

    private boolean isLocked(ApplicationUser applicationUser) {
        LocalDateTime lockedUntil = applicationUser.getLockedUntil();
        if (lockedUntil == null) {
            return false;
        }

        if (lockedUntil.isAfter(LocalDateTime.now())) {
            return true;
        }

        applicationUser.setLockedUntil(null);
        applicationUser.setFailedLoginAttempts(0);
        userRepository.save(applicationUser);
        log.info("Unlocked account after lock timeout for {}", applicationUser.getEmail());
        return false;
    }

    private boolean isEnabled(ApplicationUser applicationUser) {
        return applicationUser.getEnabled() == null || Boolean.TRUE.equals(applicationUser.getEnabled());
    }

    private void recordFailedLogin(ApplicationUser applicationUser) {
        int failedLoginAttempts = getFailedLoginAttempts(applicationUser) + 1;
        applicationUser.setFailedLoginAttempts(failedLoginAttempts);
        if (failedLoginAttempts >= securityProperties.getMaxFailedLoginAttempts()) {
            applicationUser.setLockedUntil(LocalDateTime.now().plusSeconds(securityProperties.getLoginLockDurationSeconds()));
            log.warn("Locked account {} after {} failed login attempts", applicationUser.getEmail(), failedLoginAttempts);
        } else {
            log.warn("Failed login attempt {} for {}", failedLoginAttempts, applicationUser.getEmail());
        }
        userRepository.save(applicationUser);
    }

    private void resetLoginAttempts(ApplicationUser applicationUser) {
        if (getFailedLoginAttempts(applicationUser) == 0 && applicationUser.getLockedUntil() == null) {
            return;
        }
        applicationUser.setFailedLoginAttempts(0);
        applicationUser.setLockedUntil(null);
        userRepository.save(applicationUser);
    }

    private int getFailedLoginAttempts(ApplicationUser applicationUser) {
        if (applicationUser.getFailedLoginAttempts() == null) {
            return 0;
        }
        return applicationUser.getFailedLoginAttempts();
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String generateVerificationCode() {
        SecureRandom random = new SecureRandom();
        int code = 100000 + random.nextInt(900000);
        return String.valueOf(code);
    }

    @Override
    @Transactional
    public void updatePreferredLanguage(String email, String languageTag) {
        String normalized = normalizeLanguage(languageTag);
        userRepository.findByEmailIgnoreCase(normalizeEmail(email)).ifPresent(user -> {
            if (!normalized.equals(user.getLanguage())) {
                user.setLanguage(normalized);
                userRepository.save(user);
            }
        });
    }

    private static String normalizeLanguage(String languageTag) {
        if (languageTag == null) {
            return "en";
        }
        String tag = languageTag.trim().toLowerCase(Locale.ROOT);
        if (tag.startsWith("de")) {
            return "de";
        }
        if (tag.startsWith("zh") || tag.startsWith("ch")) {
            return "zh";
        }
        return "en";
    }
}
