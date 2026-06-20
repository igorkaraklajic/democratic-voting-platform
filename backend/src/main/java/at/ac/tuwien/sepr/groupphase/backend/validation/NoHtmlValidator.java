package at.ac.tuwien.sepr.groupphase.backend.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NoHtmlValidator implements ConstraintValidator<NoHtml, String> {

    private static final Logger log = LoggerFactory.getLogger(NoHtmlValidator.class);
    private static final Cleaner cleaner = new Cleaner(Safelist.none());

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        log.trace("isValid(valuePresent={})", value != null && !value.isBlank());

        if (value == null) {
            return true;
        }

        Document document = Jsoup.parseBodyFragment(value);
        boolean valid = cleaner.isValid(document);
        if (!valid) {
            log.warn("Rejected text input containing HTML");
        }
        return valid;
    }
}