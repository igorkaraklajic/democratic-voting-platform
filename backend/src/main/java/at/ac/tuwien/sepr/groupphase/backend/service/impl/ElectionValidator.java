package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.dto.create.ElectionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.OptionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.QuestionCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.create.TransferCreateDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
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
public class ElectionValidator {

    private static final Logger log = LoggerFactory.getLogger(ElectionValidator.class);
    private static final Cleaner cleaner = new Cleaner(Safelist.none());

    public void validate(ElectionCreateDto dto) throws ValidationListException {
        log.trace("validate(dtoPresent={})", dto != null);

        List<String> validationErrors = new ArrayList<>();
        if (dto == null) {
            throw new ValidationListException("Election data cannot be empty", null);
        }

        validateDates(dto, validationErrors);
        validateContent(dto.title(), "Title", 255, true, validationErrors);
        validateTransfers(dto.transfers(), validationErrors);

        if (dto.description() != null) {
            validateContent(dto.description(), "Description", 1023, false, validationErrors);
        }
        if (dto.customMail() != null) {
            validateContent(dto.customMail(), "Custom mail", 4096, false, validationErrors);
        }

        for (int i = 0; i < dto.questions().size(); i++) {
            validateQuestion(dto.questions().get(i), i + 1, validationErrors);
        }

        if (!validationErrors.isEmpty()) {
            log.warn("Election validation failed with {} errors", validationErrors.size());
            throw new ValidationListException("Error during Validation of Election Data", validationErrors);
        }
    }


    private void validateDates(ElectionCreateDto dto, List<String>  validationErrors) {
        log.trace("validateDates(startAt={}, endAt={})", dto.startAt(), dto.endAt());

        OffsetDateTime now = OffsetDateTime.now();

        if (dto.startAt() != null && dto.startAt().isBefore(now)) {
            validationErrors.add("Election start date cannot be in the past");
        }

        if (dto.endAt() != null && dto.startAt() != null && dto.endAt().isBefore(dto.startAt())) {
            validationErrors.add("Election end date must be after the start date");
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
            validationErrors.add("Active election cannot be deleted");
            log.warn("Rejected delete validation for active election id={}", election.getId());
            throw new ValidationListException("Active election cannot be deleted", validationErrors);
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
            validationErrors.add("Election has transitive transfers present");
        }
    }
}
