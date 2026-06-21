package at.ac.tuwien.sepr.groupphase.backend.unittests;

import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.OptionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.QuestionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.TransferCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.entity.QuestionType;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.OffsetDateTime;
import java.util.List;

import static at.ac.tuwien.sepr.groupphase.backend.basetest.ElectionTestFactory.anElection;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Endpoint-layer tests for the CRUD "create election" feature (POST /api/elections).
 */
public class ElectionEndpointTest extends AbstractElectionEndpointTest {

    private MockHttpServletResponse postElection(ElectionCreateDto dto) throws Exception {
        return perform(withJson(post(ELECTION_URI), dto));
    }

    // ----- happy path -----

    @Test
    public void givenValidElection_whenPost_thenCreatedAndReturnsPersistedId() throws Exception {
        MockHttpServletResponse response = postElection(anElection().build());

        assertAll(
            () -> assertEquals(HttpStatus.CREATED.value(), response.getStatus()),
            () -> assertEquals(MediaType.APPLICATION_JSON_VALUE, response.getContentType())
        );

        ElectionResponseDto created = jsonMapper.readValue(response.getContentAsString(), ElectionResponseDto.class);
        assertNotNull(created.electionId());
        assertTrue(electionRepository.findById(created.electionId()).isPresent());
    }

    @Test
    public void givenValidElection_whenPost_thenPersistedWithScheduledStatusAndCallingCreator() throws Exception {
        MockHttpServletResponse response = postElection(anElection().withTitle("Board Election").build());

        ElectionResponseDto created = jsonMapper.readValue(response.getContentAsString(), ElectionResponseDto.class);
        Election persisted = electionRepository.findById(created.electionId()).orElseThrow();

        assertAll(
            () -> assertEquals("Board Election", persisted.getTitle()),
            () -> assertEquals(ElectionStatus.SCHEDULED, persisted.getStatus()),
            () -> assertEquals(creatorId, persisted.getCreatorId())
        );
    }

    @Test
    public void givenTitleWithMaximumLength_whenPost_thenCreated() throws Exception {
        MockHttpServletResponse response = postElection(anElection().withTitle("d".repeat(255)).build());

        assertEquals(HttpStatus.CREATED.value(), response.getStatus());
    }

    // ----- authentication -----

    @Test
    public void givenNoAuthentication_whenPost_thenUnauthorizedOrForbidden() throws Exception {
        MockHttpServletResponse response =
            performUnauthenticated(withJson(post(ELECTION_URI), anElection().build()));

        int status = response.getStatus();
        assertTrue(status == HttpStatus.UNAUTHORIZED.value() || status == HttpStatus.FORBIDDEN.value(),
            "Expected 401 or 403 but was " + status);
        assertEquals(0, electionRepository.count());
    }

    // ----- bean validation (@Valid -> 400) -----

    @Test
    public void givenBlankTitle_whenPost_thenBadRequestAndNothingPersisted() throws Exception {
        MockHttpServletResponse response = postElection(anElection().withTitle("   ").build());

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
        assertEquals(0, electionRepository.count());
    }

    @Test
    public void givenNullTitle_whenPost_thenBadRequest() throws Exception {
        MockHttpServletResponse response = postElection(anElection().withTitle(null).build());

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
        assertEquals(0, electionRepository.count());
    }

    @Test
    public void givenTitleExceedingMaxLength_whenPost_thenBadRequest() throws Exception {
        MockHttpServletResponse response = postElection(anElection().withTitle("t".repeat(256)).build());

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
        assertEquals(0, electionRepository.count());
    }

    @Test
    public void givenNoQuestions_whenPost_thenBadRequest() throws Exception {
        MockHttpServletResponse response = postElection(anElection().withQuestions(List.of()).build());

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
        assertEquals(0, electionRepository.count());
    }

    @Test
    public void givenNoVoters_whenPost_thenBadRequest() throws Exception {
        MockHttpServletResponse response = postElection(anElection().withVoters(List.of()).build());

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
        assertEquals(0, electionRepository.count());
    }

    @Test
    public void givenVoterWithInvalidEmail_whenPost_thenBadRequest() throws Exception {
        MockHttpServletResponse response = postElection(anElection().withVoterEmails("not-an-email").build());

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
        assertEquals(0, electionRepository.count());
    }

    @Test
    public void givenEmptyPublicKey_whenPost_thenBadRequest() throws Exception {
        MockHttpServletResponse response = postElection(anElection().withPublicKey("").build());

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
        assertEquals(0, electionRepository.count());
    }

    // ----- domain validation (ElectionValidatorImpl -> 400) -----

    @Test
    public void givenStartDateInPast_whenPost_thenBadRequest() throws Exception {
        MockHttpServletResponse response = postElection(
            anElection().withStartAt(OffsetDateTime.now().minusHours(1)).build());

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
        assertEquals(0, electionRepository.count());
    }

    @Test
    public void givenEndDateBeforeStartDate_whenPost_thenBadRequest() throws Exception {
        MockHttpServletResponse response = postElection(anElection()
            .withStartAt(OffsetDateTime.now().plusHours(2))
            .withEndAt(OffsetDateTime.now().plusHours(1))
            .build());

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
        assertEquals(0, electionRepository.count());
    }

    @Test
    public void givenMinChoicesGreaterThanOptionCount_whenPost_thenBadRequest() throws Exception {
        QuestionCreateDto impossible = new QuestionCreateDto(
            "Pick at least three", QuestionType.MULTIPLE_CHOICE, 3, 3, List.of(new OptionCreateDto("Only one")));
        MockHttpServletResponse response = postElection(anElection().withQuestions(List.of(impossible)).build());

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
        assertEquals(0, electionRepository.count());
    }

    @Test
    public void givenTransitiveTransfers_whenPost_thenBadRequest() throws Exception {
        MockHttpServletResponse response = postElection(anElection()
            .withVoterEmails("a@example.com", "b@example.com", "c@example.com")
            .withTransfers(List.of(
                new TransferCreateDto("a@example.com", "b@example.com"),
                new TransferCreateDto("b@example.com", "c@example.com")))
            .build());

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
        assertEquals(0, electionRepository.count());
    }
}
