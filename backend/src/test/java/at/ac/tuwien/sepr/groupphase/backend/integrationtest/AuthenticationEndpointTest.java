package at.ac.tuwien.sepr.groupphase.backend.integrationtest;

import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserLoginDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.login.UserRegistrationDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.json.JsonMapper;
import java.time.LocalDateTime;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import org.junit.jupiter.api.extension.RegisterExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@AutoConfigureMockMvc
public class AuthenticationEndpointTest {

    @RegisterExtension
    static GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP);

    private static final String AUTHENTICATION_URI = "/api/v1/authentication";
    private static final String REGISTER_URI = AUTHENTICATION_URI + "/register";
    private static final String EMAIL = "admin@example.com";
    private static final String USERNAME = "VoteFlowTeam";
    private static final String PASSWORD = "VoteFlow9!Safe";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    public void beforeEach() {
        userRepository.deleteAll();
    }

    @Test
    public void givenValidRegistration_whenRegister_thenCreatedUserWithoutPassword() throws Exception {
        MockHttpServletResponse response = register(EMAIL, USERNAME, PASSWORD);

        assertAll(
            () -> assertEquals(HttpStatus.CREATED.value(), response.getStatus()),
            () -> assertEquals(MediaType.APPLICATION_JSON_VALUE, response.getContentType()),
            () -> assertTrue(response.getContentAsString().contains("\"email\":\"" + EMAIL + "\"")),
            () -> assertFalse(response.getContentAsString().contains(PASSWORD))
        );
    }

    @Test
    public void givenValidRegistration_whenRegister_thenStoredPasswordIsBcryptHash() throws Exception {
        register(EMAIL, USERNAME, PASSWORD);

        ApplicationUser applicationUser = userRepository.findByEmailIgnoreCase(EMAIL).orElseThrow();

        assertAll(
            () -> assertNotEquals(PASSWORD, applicationUser.getPassword()),
            () -> assertTrue(passwordEncoder.matches(PASSWORD, applicationUser.getPassword()))
        );
    }

    @Test
    public void givenRegisteredUser_whenLogin_thenBearerTokenReturned() throws Exception {
        register(EMAIL, USERNAME, PASSWORD);

        ApplicationUser user = userRepository.findByEmailIgnoreCase(EMAIL).orElseThrow();
        user.setEnabled(true);
        userRepository.save(user);

        MockHttpServletResponse response = login(EMAIL, PASSWORD);

        assertAll(
            () -> assertEquals(HttpStatus.OK.value(), response.getStatus()),
            () -> assertTrue(response.getContentAsString().startsWith("Bearer "))
        );
    }

    @Test
    public void givenDuplicateEmail_whenRegister_thenConflict() throws Exception {
        register(EMAIL, USERNAME, PASSWORD);

        ApplicationUser user = userRepository.findByEmailIgnoreCase(EMAIL).orElseThrow();
        user.setEnabled(true);
        userRepository.save(user);

        MockHttpServletResponse response = register(EMAIL.toUpperCase(), USERNAME, PASSWORD);

        assertEquals(HttpStatus.CONFLICT.value(), response.getStatus());
    }

    @Test
    public void givenInvalidEmail_whenRegister_thenBadRequest() throws Exception {
        MockHttpServletResponse response = register("not-an-email", USERNAME, PASSWORD);

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
    }

    @Test
    public void givenWeakPassword_whenRegister_thenBadRequestWithValidationMessages() throws Exception {
        MockHttpServletResponse response = register(EMAIL, USERNAME, "weak");

        assertAll(
            () -> assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus()),
            () -> assertTrue(response.getContentAsString().contains("errors"))
        );
    }

    @Test
    public void givenBlankRegistrationInput_whenRegister_thenBadRequest() throws Exception {
        MockHttpServletResponse response = register(" ", " ", " ");

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
    }

    @Test
    public void givenOversizedRegistrationInput_whenRegister_thenBadRequest() throws Exception {
        MockHttpServletResponse response = register("a".repeat(255) + "@example.com","A".repeat(65), "A".repeat(65));

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
    }

    @Test
    public void givenBlankLoginInput_whenLogin_thenBadRequest() throws Exception {
        MockHttpServletResponse response = login(" ", " ");

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
    }

    @Test
    public void givenOversizedLoginInput_whenLogin_thenBadRequest() throws Exception {
        MockHttpServletResponse response = login("a".repeat(255) + "@example.com", "A".repeat(65));

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
    }

    @Test
    public void givenWrongPassword_whenLogin_thenUnauthorizedWithGenericMessage() throws Exception {
        register(EMAIL, USERNAME, PASSWORD);

        ApplicationUser user = userRepository.findByEmailIgnoreCase(EMAIL).orElseThrow();
        user.setEnabled(true);
        userRepository.save(user);

        MockHttpServletResponse response = login(EMAIL, "WrongPassword9!");

        assertAll(
            () -> assertEquals(HttpStatus.UNAUTHORIZED.value(), response.getStatus()),
            () -> assertEquals("Username or password is incorrect", response.getContentAsString())
        );
    }

    @Test
    public void givenTooManyWrongPasswords_whenLogin_thenAccountIsLocked() throws Exception {
        register(EMAIL, USERNAME, PASSWORD);

        ApplicationUser user = userRepository.findByEmailIgnoreCase(EMAIL).orElseThrow();
        user.setEnabled(true);
        userRepository.save(user);

        login(EMAIL, "WrongPassword9!");
        login(EMAIL, "WrongPassword9!");

        ApplicationUser applicationUser = userRepository.findByEmailIgnoreCase(EMAIL).orElseThrow();
        MockHttpServletResponse response = login(EMAIL, PASSWORD);

        assertAll(
            () -> assertEquals(HttpStatus.UNAUTHORIZED.value(), response.getStatus()),
            () -> assertEquals(2, applicationUser.getFailedLoginAttempts()),
            () -> assertNotNull(applicationUser.getLockedUntil()),
            () -> assertTrue(applicationUser.getLockedUntil().isAfter(LocalDateTime.now()))
        );
    }

    @Test
    public void givenFailedAttempt_whenLoginSucceeds_thenFailedAttemptsAreReset() throws Exception {
        register(EMAIL, USERNAME, PASSWORD);

        ApplicationUser user = userRepository.findByEmailIgnoreCase(EMAIL).orElseThrow();
        user.setEnabled(true);
        userRepository.save(user);

        login(EMAIL, "WrongPassword9!");

        MockHttpServletResponse response = login(EMAIL, PASSWORD);
        ApplicationUser applicationUser = userRepository.findByEmailIgnoreCase(EMAIL).orElseThrow();

        assertAll(
            () -> assertEquals(HttpStatus.OK.value(), response.getStatus()),
            () -> assertEquals(0, applicationUser.getFailedLoginAttempts()),
            () -> assertNull(applicationUser.getLockedUntil())
        );
    }

    private MockHttpServletResponse register(String email, String userName, String password) throws Exception {
        UserRegistrationDto userRegistrationDto = new UserRegistrationDto(email, userName, password);
        String body = jsonMapper.writeValueAsString(userRegistrationDto);

        MvcResult mvcResult = mockMvc.perform(post(REGISTER_URI)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andDo(print())
            .andReturn();
        return mvcResult.getResponse();
    }

    private MockHttpServletResponse login(String email, String password) throws Exception {
        UserLoginDto userLoginDto = new UserLoginDto();
        userLoginDto.setEmail(email);
        userLoginDto.setPassword(password);
        String body = jsonMapper.writeValueAsString(userLoginDto);

        MvcResult mvcResult = mockMvc.perform(post(AUTHENTICATION_URI)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andDo(print())
            .andReturn();
        return mvcResult.getResponse();
    }
}
