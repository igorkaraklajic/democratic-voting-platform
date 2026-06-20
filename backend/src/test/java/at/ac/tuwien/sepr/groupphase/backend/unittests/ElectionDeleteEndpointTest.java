package at.ac.tuwien.sepr.groupphase.backend.unittests;

import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;

import static at.ac.tuwien.sepr.groupphase.backend.basetest.ElectionTestFactory.anElection;
import static at.ac.tuwien.sepr.groupphase.backend.basetest.ElectionTestFactory.singleChoiceQuestion;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Endpoint-layer tests for the CRUD "delete election" feature (DELETE /api/elections/{id}).
 */
public class ElectionDeleteEndpointTest extends AbstractElectionEndpointTest {

    private MockHttpServletResponse deleteElection(long id) throws Exception {
        return perform(delete(ELECTION_URI + "/" + id));
    }

    private int getStatus(long id) throws Exception {
        return perform(get(ELECTION_URI + "/" + id)).getStatus();
    }

    // ----- happy path -----

    @Test
    public void givenExistingElection_whenDelete_thenNoContent() throws Exception {
        long id = createElection(anElection().build());

        MockHttpServletResponse response = deleteElection(id);

        assertEquals(HttpStatus.NO_CONTENT.value(), response.getStatus());
    }

    @Test
    public void givenExistingElection_whenDelete_thenRecordIsGoneAndFollowUpGetReturnsNotFound() throws Exception {
        long id = createElection(anElection().build());

        deleteElection(id);

        assertAll(
            () -> assertEquals(0, electionRepository.count()),
            () -> assertEquals(HttpStatus.NOT_FOUND.value(), getStatus(id))
        );
    }

    @Test
    public void givenElectionWithVotersAndQuestions_whenDelete_thenRelatedEntitiesAreCascadeDeleted() throws Exception {
        long id = createElection(anElection()
            .withVoterEmails("a@example.com", "b@example.com", "c@example.com")
            .withQuestions(List.of(
                singleChoiceQuestion("Q1?", "A", "B"),
                singleChoiceQuestion("Q2?", "C", "D")))
            .build());
        assertEquals(3, voterRepository.count());

        deleteElection(id);

        assertAll(
            () -> assertEquals(0, electionRepository.count()),
            () -> assertEquals(0, voterRepository.count())
        );
    }

    // ----- not found / double delete -----

    @Test
    public void givenNonExistentElection_whenDelete_thenNotFound() throws Exception {
        MockHttpServletResponse response = deleteElection(999_999L);

        assertEquals(HttpStatus.NOT_FOUND.value(), response.getStatus());
    }

    @Test
    public void givenElectionDeletedOnce_whenDeletedAgain_thenSecondAttemptReturnsNotFound() throws Exception {
        long id = createElection(anElection().build());

        assertEquals(HttpStatus.NO_CONTENT.value(), deleteElection(id).getStatus());
        assertEquals(HttpStatus.NOT_FOUND.value(), deleteElection(id).getStatus());
    }

    // ----- domain rules -----

    @Test
    public void givenActiveElection_whenDelete_thenBadRequestAndStillPresent() throws Exception {
        long id = createElection(anElection().build());
        Election election = electionRepository.findById(id).orElseThrow();
        election.setStatus(ElectionStatus.ACTIVE);
        electionRepository.save(election);

        MockHttpServletResponse response = deleteElection(id);

        assertAll(
            () -> assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus()),
            () -> assertEquals(1, electionRepository.count())
        );
    }

    // ----- authorization -----

    @Test
    public void givenNoAuthentication_whenDelete_thenUnauthorizedOrForbidden() throws Exception {
        long id = createElection(anElection().build());

        MockHttpServletResponse response = performUnauthenticated(delete(ELECTION_URI + "/" + id));

        int status = response.getStatus();
        assertTrue(status == HttpStatus.UNAUTHORIZED.value() || status == HttpStatus.FORBIDDEN.value(),
            "Expected 401 or 403 but was " + status);
        assertEquals(1, electionRepository.count());
    }

    @Test
    public void givenElectionOwnedByAnotherUser_whenDelete_thenBadRequestAndStillPresent() throws Exception {
        long id = createElection(anElection().build());
        saveUser(OTHER_USER_EMAIL, OTHER_USERNAME);

        MockHttpServletResponse response = performAs(delete(ELECTION_URI + "/" + id), OTHER_USER_EMAIL);

        assertAll(
            () -> assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus()),
            () -> assertEquals(1, electionRepository.count())
        );
    }
}
