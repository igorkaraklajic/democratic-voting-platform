package at.ac.tuwien.sepr.groupphase.backend.integrationtest;

import at.ac.tuwien.sepr.groupphase.backend.dto.VoterValidationDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.repository.VoterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@AutoConfigureMockMvc
public class VoterEndpointTest {

    private static final String VALIDATE_URI = "/api/voter/validate";
    private static final String VALID_FINGERPRINT = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    private static final String VOTER_EMAIL = "voter@example.com";
    private static final long ELECTION_ID = 123L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private VoterRepository voterRepository;

    @BeforeEach
    public void beforeEach() {
        voterRepository.deleteAll();
    }

    @Test
    public void givenValidFingerprint_whenValidateVoter_thenPublicResponseDoesNotExposeSensitiveFields() throws Exception {
        voterRepository.save(new Voter(null, ELECTION_ID, VOTER_EMAIL, VoterStatus.INVITED, VALID_FINGERPRINT));

        MockHttpServletResponse response = validateFingerprint(VALID_FINGERPRINT);

        assertAll(
            () -> assertEquals(HttpStatus.OK.value(), response.getStatus()),
            () -> assertEquals(MediaType.APPLICATION_JSON_VALUE, response.getContentType()),
            () -> assertTrue(response.getContentAsString().contains("\"electionId\":" + ELECTION_ID)),
            () -> assertTrue(response.getContentAsString().contains("\"status\":\"INVITED\"")),
            () -> assertFalse(response.getContentAsString().contains(VOTER_EMAIL)),
            () -> assertFalse(response.getContentAsString().contains(VALID_FINGERPRINT)),
            () -> assertFalse(response.getContentAsString().contains("voterFingerprint")),
            () -> assertFalse(response.getContentAsString().contains("email"))
        );
    }

    @Test
    public void givenBlankFingerprint_whenValidateVoter_thenBadRequest() throws Exception {
        MockHttpServletResponse response = validateFingerprint(" ");

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
    }

    @Test
    public void givenNonHexFingerprint_whenValidateVoter_thenBadRequest() throws Exception {
        MockHttpServletResponse response = validateFingerprint("z".repeat(64));

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
    }

    @Test
    public void givenWrongLengthFingerprint_whenValidateVoter_thenBadRequest() throws Exception {
        MockHttpServletResponse response = validateFingerprint("a".repeat(63));

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
    }

    private MockHttpServletResponse validateFingerprint(String fingerprint) throws Exception {
        String body = jsonMapper.writeValueAsString(new VoterValidationDto(fingerprint));

        MvcResult mvcResult = mockMvc.perform(post(VALIDATE_URI)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andDo(print())
            .andReturn();
        return mvcResult.getResponse();
    }
}
