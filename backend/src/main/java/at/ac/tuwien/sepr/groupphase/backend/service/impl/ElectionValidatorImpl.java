package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionUpdateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.OptionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.QuestionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.TransferCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.exception.BackendErrorCodes;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
import at.ac.tuwien.sepr.groupphase.backend.service.ElectionValidator;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
public class ElectionValidatorImpl implements ElectionValidator {

    private static final Logger log = LoggerFactory.getLogger(ElectionValidatorImpl.class);
    private static final Cleaner cleaner = new Cleaner(Safelist.none());

    public void validateForCreate(ElectionCreateDto dto) throws ValidationListException {
        log.trace("validate(dtoPresent={})", dto != null);
        if (dto == null) {
            throw new ValidationListException(BackendErrorCodes.ELECTION_DATA_EMPTY, null);
        }
        // The public key is the only create-only field and is already enforced by @NotEmpty bean
        // validation; everything else shares the same domain rules as an update.
        validateCommon(dto.title(), dto.description(), dto.startAt(), dto.endAt(),
            dto.questions(), dto.customMail(), dto.transfers());
    }

    public void validateForUpdate(ElectionUpdateDto dto) throws ValidationListException {
        if (dto == null) {
            throw new ValidationListException(BackendErrorCodes.ELECTION_DATA_EMPTY, null);
        }
        validateCommon(dto.title(), dto.description(), dto.startAt(), dto.endAt(),
            dto.questions(), dto.customMail(), dto.transfers());
    }

    private void validateCommon(String title, String description, OffsetDateTime startAt, OffsetDateTime endAt,
                                List<QuestionCreateDto> questions, String customMail, List<TransferCreateDto> transfers)
            throws ValidationListException {
        List<String> validationErrors = new ArrayList<>();

        validateDates(startAt, endAt, validationErrors);
        validateContent(title, "Title", 255, true, validationErrors);
        validateTransfers(transfers, validationErrors);

        if (description != null) {
            validateContent(description, "Description", 1023, false, validationErrors);
        }
        if (customMail != null) {
            validateContent(customMail, "Custom mail", 4096, false, validationErrors);
        }

        for (int i = 0; i < questions.size(); i++) {
            validateQuestion(questions.get(i), i + 1, validationErrors);
        }

        if (!validationErrors.isEmpty()) {
            log.warn("Election validation failed with {} errors", validationErrors.size());
            throw new ValidationListException(BackendErrorCodes.ELECTION_VALIDATION_FAILED, validationErrors);
        }
    }


    private void validateDates(OffsetDateTime startAt, OffsetDateTime endAt, List<String> validationErrors) {
        log.trace("validateDates(startAt={}, endAt={})", startAt, endAt);

        OffsetDateTime now = OffsetDateTime.now();

        if (startAt != null && startAt.isBefore(now)) {
            validationErrors.add(BackendErrorCodes.ELECTION_START_IN_PAST);
        }

        if (endAt != null && startAt != null && endAt.isBefore(startAt)) {
            validationErrors.add(BackendErrorCodes.ELECTION_END_BEFORE_START);
        }
    }

    private void validateQuestion(QuestionCreateDto question, int index, List<String> validationErrors) {
        log.trace("validateQuestion(index={}, options={})", index, question.options().size());

        String prefix = "Question " + (index) + ": ";
        validateContent(question.text(), prefix + "Text", 1023, true, validationErrors);

        int numOptions = question.options().size();
        if (numOptions < question.minChoices()) {
            validationErrors.add(prefix + "Logical Error - Choosing at least " + question.minChoices()
                + " options out of " + numOptions + " is not possible");
        }
        if (numOptions < question.maxChoices()) {
            validationErrors.add("Logical Error - Maximal votes cannot "
                + "exceed the number of options available");
        }

        for (int i = 0; i < question.options().size(); i++) {
            validateOption(question.options().get(i), prefix + "Option " + (i + 1) + ": ", validationErrors);
        }
    }

    private void validateOption(OptionCreateDto option, String prefix, List<String> validationErrors) {
        log.trace("validateOption(prefix={})", prefix);
        validateContent(option.text(), prefix + "Text", 255, true, validationErrors);
    }

    public void validateDelete(Election election) throws ValidationListException {
        log.trace("validateDelete(electionId={}, status={})", election.getId(), election.getStatus());

        if (election.getStatus().equals(ElectionStatus.ACTIVE)) {
            List<String> validationErrors = new ArrayList<>();
            validationErrors.add(BackendErrorCodes.ELECTION_ACTIVE_DELETE);
            log.warn("Rejected delete validation for active election id={}", election.getId());
            throw new ValidationListException(BackendErrorCodes.ELECTION_ACTIVE_DELETE, validationErrors);
        }
    }

    private void validateContent(String content, String fieldName, int maxLength, boolean required, List<String> validationErrors) {
        log.trace("validateContent(fieldName={}, maxLength={}, required={}, present={})",
            fieldName, maxLength, required, content != null && !content.isBlank());

        if (content == null || content.isBlank()) {
            if (required) {
                validationErrors.add(fieldName + " cannot be empty");
            }
            return;
        }

        if (content.length() > maxLength) {
            validationErrors.add(fieldName + " must not exceed " + maxLength + " characters");
        }

        Document document = Jsoup.parseBodyFragment(content);
        if (!cleaner.isValid(document)) {
            validationErrors.add(fieldName + " must not contain HTML");
        }
    }

    private void validateTransfers(List<TransferCreateDto> transfers, List<String> validationErrors) {
        List<String> fromEmails = transfers.stream()
                                           .map(TransferCreateDto::from)
                                           .toList();

        List<String> toEmails = transfers.stream()
                                         .map(TransferCreateDto::to)
                                         .toList();

        boolean hasNoOverlap = Collections.disjoint(fromEmails, toEmails);
        if (!hasNoOverlap) {
            validationErrors.add(BackendErrorCodes.ELECTION_TRANSITIVE_TRANSFER);
        }
    }
}
