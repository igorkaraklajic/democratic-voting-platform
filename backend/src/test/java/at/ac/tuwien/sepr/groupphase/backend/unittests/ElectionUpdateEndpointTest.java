package at.ac.tuwien.sepr.groupphase.backend.unittests;

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionContextDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionUpdateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.response.ElectionResponseDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static at.ac.tuwien.sepr.groupphase.backend.basetest.ElectionTestFactory.anElection;
import static at.ac.tuwien.sepr.groupphase.backend.basetest.ElectionTestFactory.singleChoiceQuestion;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Endpoint-layer tests for the CRUD "update election" feature (PUT /api/elections/{id}).
 *
 * <p>The PUT is a full-replacement update: the client re-sends the complete election payload (an
 * {@link ElectionUpdateDto}, which unlike create carries no public key), the server keeps the id /
 * creator / scheduled status and replaces everything else. These tests verify the persisted state
 * through a follow-up GET, since the PUT response only carries the election id.
 */
public class ElectionUpdateEndpointTest extends AbstractElectionEndpointTest {

    private MockHttpServletResponse putElection(long id, ElectionUpdateDto dto) throws Exception {
        return perform(withJson(put(ELECTION_URI + "/" + id), dto));
    }

    private ElectionContextDto getElection(long id) throws Exception {
        MockHttpServletResponse response = perform(get(ELECTION_URI + "/" + id));
        assertEquals(HttpStatus.OK.value(), response.getStatus());
        return jsonMapper.readValue(response.getContentAsString(), ElectionContextDto.class);
    }

    // ----- happy path -----

    @Test
    public void givenValidUpdateWithoutPublicKey_whenPut_thenOkAndReturnsSameElectionId() throws Exception {
        long id = createElection(anElection().build());

        MockHttpServletResponse response = putElection(id, anElection().withTitle("Renamed").buildUpdate());

        assertAll(
            () -> assertEquals(HttpStatus.OK.value(), response.getStatus()),
            () -> assertEquals(MediaType.APPLICATION_JSON_VALUE, response.getContentType())
        );
        ElectionResponseDto body = jsonMapper.readValue(response.getContentAsString(), ElectionResponseDto.class);
        assertEquals(id, body.electionId());
    }

    @Test
    public void givenUpdatedTitle_whenPut_thenResponseStateReflectsNewTitle() throws Exception {
        long id = createElection(anElection().withTitle("Old Title").build());

        putElection(id, anElection().withTitle("New Title").buildUpdate());

        assertEquals("New Title", getElection(id).title());
    }

    @Test
    public void givenUpdatedDescription_whenPut_thenDescriptionPersisted() throws Exception {
        long id = createElection(anElection().withDescription("old").build());

        putElection(id, anElection().withDescription("brand new description").buildUpdate());

        assertEquals("brand new description", getElection(id).description());
    }

    @Test
    public void givenUpdatedDates_whenPut_thenDatesPersisted() throws Exception {
        long id = createElection(anElection().build());
        OffsetDateTime newStart = OffsetDateTime.now().plusDays(1).withNano(0);
        OffsetDateTime newEnd = OffsetDateTime.now().plusDays(2).withNano(0);

        putElection(id, anElection().withStartAt(newStart).withEndAt(newEnd).buildUpdate());

        ElectionContextDto updated = getElection(id);
        assertAll(
            () -> assertTrue(updated.startAt().isEqual(newStart)),
            () -> assertTrue(updated.endAt().isEqual(newEnd))
        );
    }

    @Test
    public void givenUpdatedQuestions_whenPut_thenQuestionsAreReplaced() throws Exception {
        long id = createElection(anElection()
            .withQuestions(List.of(singleChoiceQuestion("Original question?", "A", "B")))
            .build());

        putElection(id, anElection()
            .withQuestions(List.of(singleChoiceQuestion("Replacement question?", "X", "Y", "Z")))
            .buildUpdate());

        ElectionContextDto updated = getElection(id);
        assertAll(
            () -> assertEquals(1, updated.questions().size()),
            () -> assertEquals("Replacement question?", updated.questions().get(0).text()),
            () -> assertEquals(3, updated.questions().get(0).options().size())
        );
    }

    @Test
    public void givenUpdatedVoters_whenPut_thenVotersReplacedAndOrphansRemoved() throws Exception {
        long id = createElection(anElection().withVoterEmails("old1@example.com", "old2@example.com").build());

        putElection(id, anElection().withVoterEmails("new@example.com").buildUpdate());

        ElectionContextDto updated = getElection(id);
        assertAll(
            () -> assertEquals(1, updated.voters().size()),
            () -> assertEquals("new@example.com", updated.voters().get(0).email()),
            // orphanRemoval should have deleted the two previous voters
            () -> assertEquals(1, voterRepository.count())
        );
    }

    @Test
    public void givenMultipleFieldsChanged_whenPut_thenAllPersisted() throws Exception {
        long id = createElection(anElection().build());

        putElection(id, anElection()
            .withTitle("Multi")
            .withDescription("multi desc")
            .withVoterEmails("multi@example.com")
            .buildUpdate());

        ElectionContextDto updated = getElection(id);
        assertAll(
            () -> assertEquals("Multi", updated.title()),
            () -> assertEquals("multi desc", updated.description()),
            () -> assertEquals("multi@example.com", updated.voters().get(0).email())
        );
    }

    @Test
    public void givenUnchangedFieldsResent_whenPut_thenTheyRemainUnchanged() throws Exception {
        long id = createElection(anElection().withTitle("Keep me").withDescription("keep desc").build());

        // Only the title differs; everything else is resent identically and must survive.
        putElection(id, anElection().withTitle("Changed").withDescription("keep desc").buildUpdate());

        ElectionContextDto updated = getElection(id);
        assertAll(
            () -> assertEquals("Changed", updated.title()),
            () -> assertEquals("keep desc", updated.description())
        );
    }

    @Test
    public void givenSamePayloadTwice_whenPut_thenIdempotentAndIdStable() throws Exception {
        long id = createElection(anElection().build());
        ElectionUpdateDto payload = anElection().withTitle("Stable").buildUpdate();

        ElectionResponseDto first = jsonMapper.readValue(putElection(id, payload).getContentAsString(), ElectionResponseDto.class);
        ElectionResponseDto second = jsonMapper.readValue(putElection(id, payload).getContentAsString(), ElectionResponseDto.class);

        assertAll(
            () -> assertEquals(id, first.electionId()),
            () -> assertEquals(id, second.electionId()),
            () -> assertEquals(1, electionRepository.count()),
            () -> assertEquals("Stable", getElection(id).title())
        );
    }

    @Test
    public void givenUnknownFieldInBody_whenPut_thenIgnoredAndUpdateApplied() throws Exception {
        long id = createElection(anElection().build());

        @SuppressWarnings("unchecked")
        Map<String, Object> body = jsonMapper.readValue(
            jsonMapper.writeValueAsString(anElection().withTitle("With Extra").buildUpdate()), Map.class);
        body.put("totallyUnknownField", "ignore me");

        MockHttpServletResponse response = perform(withJson(put(ELECTION_URI + "/" + id), body));

        assertEquals(HttpStatus.OK.value(), response.getStatus());
        assertEquals("With Extra", getElection(id).title());
    }

    // ----- not found / bad input -----

    @Test
    public void givenNonExistentElection_whenPut_thenNotFound() throws Exception {
        MockHttpServletResponse response = putElection(999_999L, anElection().buildUpdate());

        assertEquals(HttpStatus.NOT_FOUND.value(), response.getStatus());
    }

    @Test
    public void givenEmptyBody_whenPut_thenBadRequest() throws Exception {
        long id = createElection(anElection().build());

        MockHttpServletResponse response = perform(
            put(ELECTION_URI + "/" + id).contentType(MediaType.APPLICATION_JSON).content("{}"));

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
    }

    @Test
    public void givenBlankTitle_whenPut_thenBadRequestAndOriginalUnchanged() throws Exception {
        long id = createElection(anElection().withTitle("Untouched").build());

        MockHttpServletResponse response = putElection(id, anElection().withTitle("   ").buildUpdate());

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
        assertEquals("Untouched", getElection(id).title());
    }

    @Test
    public void givenEndDateBeforeStartDate_whenPut_thenBadRequest() throws Exception {
        long id = createElection(anElection().build());

        MockHttpServletResponse response = putElection(id, anElection()
            .withStartAt(OffsetDateTime.now().plusHours(2))
            .withEndAt(OffsetDateTime.now().plusHours(1))
            .buildUpdate());

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
    }

    @Test
    public void givenTitleExceedingMaxLength_whenPut_thenBadRequest() throws Exception {
        long id = createElection(anElection().build());

        MockHttpServletResponse response = putElection(id, anElection().withTitle("t".repeat(256)).buildUpdate());

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
    }

    // ----- authorization -----

    @Test
    public void givenNoAuthentication_whenPut_thenUnauthorizedOrForbidden() throws Exception {
        long id = createElection(anElection().build());

        MockHttpServletResponse response =
            performUnauthenticated(withJson(put(ELECTION_URI + "/" + id), anElection().buildUpdate()));

        int status = response.getStatus();
        assertTrue(status == HttpStatus.UNAUTHORIZED.value() || status == HttpStatus.FORBIDDEN.value(),
            "Expected 401 or 403 but was " + status);
    }

    @Test
    public void givenElectionOwnedByAnotherUser_whenPut_thenBadRequestAndUnchanged() throws Exception {
        long id = createElection(anElection().withTitle("Owned by creator").build());
        saveUser(OTHER_USER_EMAIL, OTHER_USERNAME);

        MockHttpServletResponse response =
            performAs(withJson(put(ELECTION_URI + "/" + id), anElection().withTitle("Hijacked").buildUpdate()), OTHER_USER_EMAIL);

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
        assertEquals("Owned by creator", getElection(id).title());
    }

    @Test
    public void givenActiveElection_whenPut_thenBadRequest() throws Exception {
        long id = createElection(anElection().build());
        // Move the election out of the editable SCHEDULED state directly in the DB.
        Election election = electionRepository.findById(id).orElseThrow();
        election.setStatus(ElectionStatus.ACTIVE);
        electionRepository.save(election);

        MockHttpServletResponse response = putElection(id, anElection().withTitle("Too late").buildUpdate());

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
    }
}
