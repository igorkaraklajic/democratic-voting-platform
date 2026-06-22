package at.ac.tuwien.sepr.groupphase.backend.service;

import at.ac.tuwien.sepr.groupphase.backend.dto.login.ChangeUserNameDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserChangePasswordDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserConfirmCodeDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserLoginDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserRegistrationDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserRegistrationResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserResendCodeDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

public interface UserService extends UserDetailsService {

    /**
     * Find a user in the context of Spring Security based on the email address.
     * <br>
     * For more information have a look at this tutorial:
     * https://www.baeldung.com/spring-security-authentication-with-a-database
     *
     * @param email the email address
     * @return a Spring Security user
     * @throws UsernameNotFoundException is thrown if the specified user does not exists
     */
    @Override
    UserDetails loadUserByUsername(String email) throws UsernameNotFoundException;

    /**
     * Find an application user based on the email address.
     *
     * @param email the email address
     * @return a application user
     */
    ApplicationUser findApplicationUserByEmail(String email);

    /**
     * Log in a user.
     *
     * @param userLoginDto login credentials
     * @return the JWT, if successful
     * @throws org.springframework.security.authentication.BadCredentialsException if credentials are bad
     */
    String login(UserLoginDto userLoginDto);

    /**
     * Register a new application user account.
     *
     * @param userRegistrationDto registration data
     * @return the created user without password data
     */
    UserRegistrationResponseDto register(UserRegistrationDto userRegistrationDto) throws ValidationListException;

    /**
     * Change the password of a user.
     *
     * @param changePasswordDto data with old and new password
     */
    void changePassword(UserChangePasswordDto changePasswordDto, String creatorEmail) throws ValidationListException;

    /**
     * Change the username of a user.
     *
     * @param userMail the users Email
     * @param changeUserNameDto new Username
     * @return the updated user without password data
     */
    UserDto changeUserName(ChangeUserNameDto changeUserNameDto, String userMail) throws ValidationListException;

    /**
     * get the username of a user.
     *
     * @param userMail users Email
     * @return the updated user without password data
     */
    UserDto getUserName(String userMail) throws ValidationListException;


    /**
     * Delete the account belonging to the authenticated user.
     *
     * @param email the authenticated user's email address
     */
    void deleteAccount(String email);

    /**
     * Confirm a new account.
     *
     * @param userConfirmCodeDto dto containing email to resend the code
     * @return a registration dto to signal it worked
     */
    UserRegistrationResponseDto confirmAccount(UserConfirmCodeDto userConfirmCodeDto) throws ValidationListException;

    UserRegistrationResponseDto resendCode(UserResendCodeDto userResendCodeDto) throws ValidationListException;

    /**
     * Store the user's preferred UI language so that outgoing mails can be localized.
     * The tag is normalized to one of the supported languages ("en", "de", "zh").
     *
     * @param email the user's email address
     * @param languageTag the language tag received from the client (e.g. an Accept-Language value)
     */
    void updatePreferredLanguage(String email, String languageTag);
}

