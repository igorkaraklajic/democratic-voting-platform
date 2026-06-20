package at.ac.tuwien.sepr.groupphase.backend.basetest;

import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionUpdateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.OptionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.QuestionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.TransferCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.VoterCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.QuestionType;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Builder-style factory for election test data.
 *
 * <p>Every getter returns a fresh, fully valid {@link ElectionCreateDto} so individual tests can
 * tweak just the field under test via the {@code with*} methods without repeating the whole record
 * literal. Defaults are intentionally valid (start in the future, end after start, one question with
 * two options, one voter, non-empty public key) so a bare {@code anElection().build()} always passes
 * validation.
 */
public final class ElectionTestFactory {

    private ElectionTestFactory() {
    }

    public static Builder anElection() {
        return new Builder();
    }

    public static QuestionCreateDto singleChoiceQuestion(String text, String... options) {
        return new QuestionCreateDto(
            text,
            QuestionType.SINGLE_CHOICE,
            1,
            1,
            List.of(options).stream().map(OptionCreateDto::new).toList()
        );
    }

    public static final class Builder {
        private String title = "Test Election";
        private String description = "A valid election created by the test factory";
        private OffsetDateTime startAt = OffsetDateTime.now().plusHours(1);
        private OffsetDateTime endAt = OffsetDateTime.now().plusHours(2);
        private List<QuestionCreateDto> questions =
            List.of(singleChoiceQuestion("Do we love cookies?", "Yes", "Yes hehe"));
        private List<VoterCreateDto> voters = List.of(new VoterCreateDto("voter@example.com"));
        private String customMail = "Please vote.";
        private String publicKey = "public-key";
        private List<TransferCreateDto> transfers = List.of();

        public Builder withTitle(String title) {
            this.title = title;
            return this;
        }

        public Builder withDescription(String description) {
            this.description = description;
            return this;
        }

        public Builder withStartAt(OffsetDateTime startAt) {
            this.startAt = startAt;
            return this;
        }

        public Builder withEndAt(OffsetDateTime endAt) {
            this.endAt = endAt;
            return this;
        }

        public Builder withQuestions(List<QuestionCreateDto> questions) {
            this.questions = questions;
            return this;
        }

        public Builder withVoters(List<VoterCreateDto> voters) {
            this.voters = voters;
            return this;
        }

        public Builder withVoterEmails(String... emails) {
            this.voters = List.of(emails).stream().map(VoterCreateDto::new).toList();
            return this;
        }

        public Builder withCustomMail(String customMail) {
            this.customMail = customMail;
            return this;
        }

        public Builder withPublicKey(String publicKey) {
            this.publicKey = publicKey;
            return this;
        }

        public Builder withTransfers(List<TransferCreateDto> transfers) {
            this.transfers = transfers;
            return this;
        }

        public ElectionCreateDto build() {
            return new ElectionCreateDto(
                title, description, startAt, endAt, questions, voters, customMail, publicKey, transfers);
        }

        /**
         * Builds the update payload, which carries the same fields as create except the public key
         * (the frontend never resends it on edit).
         */
        public ElectionUpdateDto buildUpdate() {
            return new ElectionUpdateDto(
                title, description, startAt, endAt, questions, voters, customMail, transfers);
        }
    }
}

// AI Disclosure. This class contains AI-assisted code