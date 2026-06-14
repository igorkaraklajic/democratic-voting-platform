package at.ac.tuwien.sepr.groupphase.backend.endpoint;

import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserChangePasswordDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserConfirmCodeDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserLoginDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserRegistrationDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserRegistrationResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserResendCodeDto;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import at.ac.tuwien.sepr.groupphase.backend.service.UserService;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping(value = "/api/v1/authentication")
public class LoginEndpoint {

    private final UserService userService;
    private static final Logger log = LoggerFactory.getLogger(ElectionEndpoint.class);


    public LoginEndpoint(UserService userService) {
        this.userService = userService;
    }

    @PermitAll
    @PostMapping
    public String login(@Valid @RequestBody UserLoginDto userLoginDto) {
        return userService.login(userLoginDto);
    }

    @PermitAll
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserRegistrationResponseDto register(@Valid @RequestBody UserRegistrationDto userRegistrationDto) {
        return userService.register(userRegistrationDto);
    }

    @Secured("ROLE_USER")
    @PutMapping
    public UserRegistrationResponseDto changePassword(@Valid @RequestBody UserChangePasswordDto userChangePasswordDto) throws ValidationListException {
        log.trace("changePassword for user with mail {}",  userChangePasswordDto.email());
        return userService.changePassword(userChangePasswordDto);
    }

    @Secured("ROLE_USER")
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAccount(Principal principal) {
        log.trace("deleteAccount for user with mail {}", principal.getName());
        userService.deleteAccount(principal.getName());
    }

    @PermitAll
    @PostMapping("/verify")
    public UserRegistrationResponseDto confirmAccount(@Valid @RequestBody UserConfirmCodeDto codeDto) throws ValidationListException {
        log.trace("confirmAccount({})", codeDto);
        return userService.confirmAccount(codeDto);
    }

    @PermitAll
    @PostMapping("/resend-code")
    public UserRegistrationResponseDto resendCode(@Valid @RequestBody UserResendCodeDto userResendMailDto) throws ValidationListException {
        log.trace("resendCode({})", userResendMailDto);
        return userService.resendCode(userResendMailDto);

    }
}
