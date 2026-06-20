package at.ac.tuwien.sepr.groupphase.backend.endpoint;

import at.ac.tuwien.sepr.groupphase.backend.dto.login.ChangeUserNameDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserDto;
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
import org.springframework.web.bind.annotation.GetMapping;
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

    private static final Logger log = LoggerFactory.getLogger(LoginEndpoint.class);

    public LoginEndpoint(UserService userService) {
        this.userService = userService;
    }

    @PermitAll
    @PostMapping
    public String login(@Valid @RequestBody UserLoginDto userLoginDto) {
        log.trace("login(email={})", userLoginDto.getEmail());
        return userService.login(userLoginDto);
    }

    @PermitAll
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserRegistrationResponseDto register(@Valid @RequestBody UserRegistrationDto userRegistrationDto) throws ValidationListException {
        log.trace("register(email={})", userRegistrationDto.email());
        return userService.register(userRegistrationDto);
    }

    @Secured("ROLE_USER")
    @PutMapping("/changePassword")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody UserChangePasswordDto userChangePasswordDto, Principal principal) throws ValidationListException {
        log.trace("changePassword for user with mail {}",  userChangePasswordDto.email());
        String creatorEmail = principal.getName();
        userService.changePassword(userChangePasswordDto, creatorEmail);
    }

    @Secured("ROLE_USER")
    @PutMapping("/changeUserName")
    public UserDto changeUserName(@Valid @RequestBody ChangeUserNameDto changeNameDto, Principal principal) throws ValidationListException {
        String userMail = principal.getName();
        log.trace("changeUserName for user with mail {}",  userMail);
        return userService.changeUserName(changeNameDto, userMail);
    }

    @Secured("ROLE_USER")
    @GetMapping()
    public UserDto getUserName(Principal principal) throws ValidationListException {
        String userMail = principal.getName();
        log.trace("get UserName for user with mail {}",  userMail);
        return userService.getUserName(userMail);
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
        log.trace("confirmAccount()");
        return userService.confirmAccount(codeDto);
    }

    @PermitAll
    @PostMapping("/resend-code")
    public UserRegistrationResponseDto resendCode(@Valid @RequestBody UserResendCodeDto userResendMailDto) throws ValidationListException {
        log.trace("resendCode(email={})", userResendMailDto.email());
        return userService.resendCode(userResendMailDto);

    }
}
