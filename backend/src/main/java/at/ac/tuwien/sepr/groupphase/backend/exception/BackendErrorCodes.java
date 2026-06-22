package at.ac.tuwien.sepr.groupphase.backend.exception;

public final class BackendErrorCodes {

    private BackendErrorCodes() {}

    // Auth / User
    public static final String CREDENTIALS_INCORRECT   = "credentialsIncorrect";
    public static final String ACCOUNT_NOT_CONFIRMED   = "accountNotConfirmed";
    public static final String EMAIL_DUPLICATE         = "emailDuplicate";
    public static final String USERNAME_EMPTY          = "usernameEmpty";
    public static final String USERNAME_TOO_LONG       = "usernameTooLong";
    public static final String USERNAME_TOO_SHORT      = "usernameTooShort";
    public static final String PASSWORD_WRONG_OWNER    = "passwordWrongOwner";
    public static final String ACCOUNT_NOT_ACTIVE      = "accountNotActive";
    public static final String USER_NOT_FOUND          = "userNotFound";
    public static final String CODE_NOT_FOUND          = "codeNotFound";
    public static final String CODE_EXPIRED            = "codeExpired";
    public static final String ALREADY_VERIFIED        = "alreadyVerified";
    public static final String ALREADY_ACTIVATED       = "alreadyActivated";
    public static final String EMAIL_RESEND_FAILED     = "emailResendFailed";
    public static final String INVALID_TOKEN           = "invalidToken";

    // General
    public static final String DATABASE_CONSTRAINT     = "databaseConstraint";
    public static final String VALIDATION_FAILED       = "validationFailed";
    public static final String VALIDATION_CODE_FAILED  = "validationCodeFailed";
    public static final String RESEND_FAILED           = "resendFailed";

    // Election
    public static final String ELECTION_DATA_EMPTY         = "electionDataEmpty";
    public static final String ELECTION_START_IN_PAST      = "electionStartInPast";
    public static final String ELECTION_END_BEFORE_START   = "electionEndBeforeStart";
    public static final String ELECTION_ACTIVE_DELETE      = "electionActiveDelete";
    public static final String ELECTION_TRANSITIVE_TRANSFER = "electionTransitiveTransfer";
    public static final String ELECTION_VALIDATION_FAILED  = "electionValidationFailed";

    // Voter / Ballot
    public static final String VOTER_NOT_FOUND          = "voterNotFound";
    public static final String VOTER_ALREADY_VOTED      = "voterAlreadyVoted";
    public static final String ELECTION_CLOSED          = "electionClosed";
    public static final String INVALID_SESSION          = "invalidSession";
    public static final String SESSION_EXPIRED          = "sessionExpired";
    public static final String ALREADY_VOTED            = "alreadyVoted";
    public static final String CAST_VOTE_FAILED         = "castVoteFailed";
    public static final String DUPLICATE_OPTION_ID      = "duplicateOptionId";
    public static final String QUESTIONS_MISMATCH       = "questionsMismatch";
    public static final String ZKP_DISJUNCTIVE_FAILED   = "zkpDisjunctiveFailed";
    public static final String INVALID_CIPHERTEXT       = "invalidCiphertext";
    public static final String OVERALL_CIPHERTEXT_INVALID = "overallCiphertextInvalid";
    public static final String OVERALL_ZKP_MISMATCH     = "overallZkpMismatch";
    public static final String OVERALL_ZKP_FAILED       = "overallZkpFailed";
    public static final String BLANK_PROOF_FAILED       = "blankProofFailed";

    // Field-level bean-validation codes (returned in the "errors" list)
    public static final String TITLE_EMPTY                = "titleEmpty";
    public static final String TITLE_TOO_LONG             = "titleTooLong";
    public static final String TITLE_HTML                 = "titleHtml";
    public static final String DESCRIPTION_TOO_LONG       = "descriptionTooLong";
    public static final String DESCRIPTION_HTML           = "descriptionHtml";
    public static final String START_AT_REQUIRED          = "startAtRequired";
    public static final String START_AT_IN_PAST           = "electionStartInPast";
    public static final String END_AT_REQUIRED            = "endAtRequired";
    public static final String END_AT_IN_PAST             = "electionEndInPast";
    public static final String QUESTIONS_EMPTY            = "questionsEmpty";
    public static final String VOTERS_EMPTY               = "votersEmpty";
    public static final String CUSTOM_MAIL_TOO_LONG       = "customMailTooLong";
    public static final String CUSTOM_MAIL_HTML           = "customMailHtml";
    public static final String PUBLIC_KEY_EMPTY           = "publicKeyEmpty";
    public static final String QUESTION_TEXT_EMPTY        = "questionTextEmpty";
    public static final String QUESTION_TEXT_TOO_LONG     = "questionTextTooLong";
    public static final String QUESTION_TEXT_HTML         = "questionTextHtml";
    public static final String QUESTION_TYPE_REQUIRED     = "questionTypeRequired";
    public static final String QUESTION_MIN_CHOICES       = "questionMinChoicesInvalid";
    public static final String QUESTION_MAX_CHOICES       = "questionMaxChoicesInvalid";
    public static final String OPTIONS_EMPTY              = "optionsEmpty";
    public static final String OPTION_TEXT_EMPTY          = "optionTextEmpty";
    public static final String OPTION_TEXT_TOO_LONG       = "optionTextTooLong";
    public static final String OPTION_TEXT_HTML           = "optionTextHtml";
    public static final String VOTER_EMAIL_EMPTY          = "voterEmailEmpty";
    public static final String VOTER_EMAIL_INVALID        = "voterEmailInvalid";
    public static final String VOTER_EMAIL_TOO_LONG       = "voterEmailTooLong";
    public static final String TRANSFER_FROM_EMPTY        = "transferFromEmpty";
    public static final String TRANSFER_FROM_INVALID      = "transferFromInvalid";
    public static final String TRANSFER_TO_EMPTY          = "transferToEmpty";
    public static final String TRANSFER_TO_INVALID        = "transferToInvalid";
}
