package at.ac.tuwien.sepr.groupphase.backend.unittests;

import at.ac.tuwien.sepr.groupphase.backend.basetest.TestData;
import at.ac.tuwien.sepr.groupphase.backend.config.properties.SecurityProperties;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.EncryptedBallotEntityRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.UserRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.VoterRepository;
import at.ac.tuwien.sepr.groupphase.backend.security.JwtTokenizer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;

/**
 * Shared wiring for election endpoint integration tests: boots the full app against an in-memory DB,
 * seeds an authenticated creator, and exposes helpers for sending (un)authenticated requests and for
 * persisting an election to act on.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@AutoConfigureMockMvc
abstract class AbstractElectionEndpointTest implements TestData {

    protected static final String CREATOR_EMAIL = "creator.MOCK@setman.at";
    protected static final String CREATOR_USERNAME = "creatorMock";
    protected static final String OTHER_USER_EMAIL = "other.MOCK@setman.at";
    protected static final String OTHER_USERNAME = "otherMock";

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JsonMapper jsonMapper;

    @Autowired
    protected JwtTokenizer jwtTokenizer;

    @Autowired
    protected SecurityProperties securityProperties;

    @Autowired
    protected ElectionRepository electionRepository;

    @Autowired
    protected VoterRepository voterRepository;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected EncryptedBallotEntityRepository encryptedBallotEntityRepository;

    protected Long creatorId;

    @BeforeEach
    void setUpDatabase() {
        encryptedBallotEntityRepository.deleteAll();
        voterRepository.deleteAll();
        electionRepository.deleteAll();
        userRepository.deleteAll();

        creatorId = saveUser(CREATOR_EMAIL, CREATOR_USERNAME);
    }

    protected Long saveUser(String email, String username) {
        ApplicationUser user = new ApplicationUser(email, username, "irrelevant-hash");
        user.setEnabled(true);
        user.setFailedLoginAttempts(0);
        return userRepository.save(user).getId();
    }

    protected String authHeaderFor(String email) {
        return jwtTokenizer.getAuthToken(email, USER_ROLES);
    }

    /**
     * Performs the request authenticated as the default creator.
     */
    protected MockHttpServletResponse perform(MockHttpServletRequestBuilder request) throws Exception {
        return performAs(request, CREATOR_EMAIL);
    }

    protected MockHttpServletResponse performAs(MockHttpServletRequestBuilder request, String email) throws Exception {
        request.header(securityProperties.getAuthHeader(), authHeaderFor(email));
        return mockMvc.perform(request).andDo(print()).andReturn().getResponse();
    }

    protected MockHttpServletResponse performUnauthenticated(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request).andDo(print()).andReturn().getResponse();
    }

    protected MockHttpServletRequestBuilder withJson(MockHttpServletRequestBuilder request, Object body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(jsonMapper.writeValueAsString(body));
    }

    /**
     * Persists an election through the real create endpoint and returns its generated id.
     */
    protected long createElection(ElectionCreateDto dto) throws Exception {
        MockHttpServletResponse response = perform(withJson(
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(ELECTION_URI), dto));
        ElectionResponseDto created = jsonMapper.readValue(response.getContentAsString(), ElectionResponseDto.class);
        return created.electionId();
    }
}

// AI Disclosure. This class contains AI-assisted code