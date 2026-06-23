package at.ac.tuwien.sepr.groupphase.backend.datagenerator;

import at.ac.tuwien.sepr.groupphase.backend.config.CryptoConstants;
import at.ac.tuwien.sepr.groupphase.backend.entity.ApplicationUser;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.entity.ElectionStatus;
import at.ac.tuwien.sepr.groupphase.backend.entity.EncryptedBallotEntity;
import at.ac.tuwien.sepr.groupphase.backend.entity.EncryptedVoteEntity;
import at.ac.tuwien.sepr.groupphase.backend.entity.Option;
import at.ac.tuwien.sepr.groupphase.backend.entity.Question;
import at.ac.tuwien.sepr.groupphase.backend.entity.QuestionType;
import at.ac.tuwien.sepr.groupphase.backend.entity.Voter;
import at.ac.tuwien.sepr.groupphase.backend.entity.VoterStatus;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * Generates demo elections (with questions, options and voters) for the generateData profile.
 * The private keys belonging to each generated election are dumped into datagen_secretkeys.txt file (inside the backend/database folder)
 * in order to decrypt the results.
 * This profile only works with less than 4 elections present in the database!
 */

@Profile("generateData")
@Component
@DependsOn("userDataGenerator")
public class ElectionDataGenerator {

    private static final Logger LOGGER = LoggerFactory.getLogger(ElectionDataGenerator.class);

    private static final String CREATOR_EMAIL = "admin@email.com";
    private static final String SECRET_KEY_FILE = "./database/datagen_secretkeys.txt";

    private final ElectionRepository electionRepository;
    private final UserRepository userRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    // collects line per generated election for the secret key dump
    private final List<String> secretKeyLines = new ArrayList<>();

    public ElectionDataGenerator(ElectionRepository electionRepository, UserRepository userRepository) {
        this.electionRepository = electionRepository;
        this.userRepository = userRepository;
    }

    @PostConstruct
    private void generateElections() {
        if (electionRepository.count() > 3) {
            LOGGER.debug("elections already generated");
            return;
        }

        ApplicationUser creator = userRepository.findByEmailIgnoreCase(CREATOR_EMAIL).orElse(null);
        if (creator == null) {
            LOGGER.warn("could not generate elections: creator {} not found", CREATOR_EMAIL);
            return;
        }
        Long creatorId = creator.getId();

        // 1) The speaker election :)
        Election sprechiWahl = new Election();
        sprechiWahl.setCreatorId(creatorId);
        sprechiWahl.setTitle("Sprecher:innen-Wahl 2028");
        sprechiWahl.setDescription("Wähle deine Sprecher:innen!");
        sprechiWahl.setStatus(ElectionStatus.SCHEDULED);
        sprechiWahl.setStartAt(OffsetDateTime.parse("2028-03-01T08:00:00+01:00"));
        sprechiWahl.setEndAt(OffsetDateTime.parse("2028-03-08T18:00:00+01:00"));
        sprechiWahl.setCustomMail("Liebe Geförderte\n\nWir wählen nun wieder unsere Sprecherinnen. bitte stimmt ab!");
        sprechiWahl.setQuestions(new ArrayList<>(List.of(
            buildQuestion(sprechiWahl, "Wer soll Sprechi werden?",
                QuestionType.SINGLE_CHOICE, 1, 1,
                List.of("Alice", "Klara", "Florentina", "ABSTAIN")),
            buildQuestion(sprechiWahl, "Was sind die wichtigsten Themen?",
                QuestionType.MULTIPLE_CHOICE, 1, 2,
                List.of("Mentoring", "Sponsoring", "Buffet-Wein :p", "Hackathon", "ABSTAIN"))
        )));
        sprechiWahl.setVoters(buildVoters(sprechiWahl, "sprecherinnenwahl", 9, VoterStatus.PENDING));
        saveWithKey(sprechiWahl);

        // 2) alumni election
        Election alumnoes = new Election();
        alumnoes.setCreatorId(creatorId);
        alumnoes.setTitle("AlumnÖS Vorstand wahl");
        alumnoes.setDescription("Wir wählen unseren Vorstand wieder.");
        alumnoes.setStatus(ElectionStatus.SCHEDULED);
        alumnoes.setStartAt(OffsetDateTime.parse("2028-09-15T09:00:00+02:00"));
        alumnoes.setEndAt(OffsetDateTime.parse("2028-09-22T20:00:00+02:00"));
        alumnoes.setCustomMail("Hey hey, bitte stimmt übee den Vorstand ab");
        alumnoes.setQuestions(new ArrayList<>(List.of(
            buildQuestion(alumnoes, "Wähle unsere:n Präsident:in",
                QuestionType.SINGLE_CHOICE, 1, 1,
                List.of("Wichael Meilch", "Kiklas Napella", "Gemini", "ABSTAIN")),
            buildQuestion(alumnoes, "Wähle unsere:n Kassier:in",
                QuestionType.SINGLE_CHOICE, 1, 1,
                List.of("Kürk", "Klara", "ABSTAIN")),
            buildQuestion(alumnoes, "Wähle deine Rechnungsprüfer:innen",
                QuestionType.MULTIPLE_CHOICE, 1, 2,
                List.of("Tina", "Flo", "Reiner", "Lukas", "Dominik", "ABSTAIN"))
        )));
        alumnoes.setVoters(buildVoters(alumnoes, "alumn", 10, VoterStatus.PENDING));
        saveWithKey(alumnoes);

        // 3) mensa (active election)
        OffsetDateTime now = OffsetDateTime.now();
        Election mensa = new Election();
        mensa.setCreatorId(creatorId);
        mensa.setTitle("Mensa Menu");
        mensa.setDescription("Stimme über das mensa Menü ab");
        mensa.setStatus(ElectionStatus.ACTIVE);
        mensa.setStartAt(now.minusDays(1));
        mensa.setEndAt(now.plusDays(6));
        mensa.setCustomMail("Hey hey, bitte stimmt über das mensa menü ab.");
        mensa.setQuestions(new ArrayList<>(List.of(
            buildQuestion(mensa, "Montag",
                QuestionType.SINGLE_CHOICE, 1, 1,
                List.of("Veganes Curry", "Pulled pork burger", "Spinat Lasagne", "ABSTAIN")),
            buildQuestion(mensa, "Dienstag",
                QuestionType.MULTIPLE_CHOICE, 1, 2,
                List.of("Mehr Burger", "Palatschinken", "Butter Brezn", "Joghurt", "ABSTAIN"))
        )));
        mensa.setVoters(buildVoters(mensa, "mensa", 8, VoterStatus.INVITED));
        saveWithKey(mensa);

        // 4) closed election - Sprechi letztes jahr
        Election boardElection = new Election();
        boardElection.setCreatorId(creatorId);
        boardElection.setTitle("Sprecher:innen-Wahl 2025");
        boardElection.setDescription("Wähle deine Sprecher:innen");
        boardElection.setStatus(ElectionStatus.CLOSED);
        boardElection.setStartAt(OffsetDateTime.parse("2025-05-01T08:00:00+02:00"));
        boardElection.setEndAt(OffsetDateTime.parse("2025-05-08T18:00:00+02:00"));
        boardElection.setCustomMail("Liebe Geförderte: absimmen, aber schnell :)");
        boardElection.setQuestions(new ArrayList<>(List.of(
            buildQuestion(boardElection, "Ich unterstütze ... als Kandidat:in für die Sprecher:innen-Wahl",
                QuestionType.MULTIPLE_CHOICE, 1, 5,
                List.of("Michael", "Florentina", "Ale", "Martin", "Alexander", "Rudi", "Rüdiger", "Leonard", "Raul", "Rakhmann", "ABSTAIN")),
            buildQuestion(boardElection, "Ich entlaste den Vorstand des letzten Jahres",
                QuestionType.SINGLE_CHOICE, 1, 1,
                List.of("Ja", "Nein", "ABSTAIN"))
        )));
        boardElection.setVoters(buildVoters(boardElection, "sprecherwahl", 50, VoterStatus.VOTED));
        saveWithKey(boardElection, 20);

        writeSecretKeyFile();
    }

    /**
     * Builds a question with its options, wiring up the back-references the same way the
     * election service does when creating an election from the frontend.
     */
    private Question buildQuestion(Election election, String text, QuestionType type,
                                   int minChoices, int maxChoices, List<String> optionTexts) {
        Question question = new Question();
        question.setText(text);
        question.setType(type);
        question.setMinChoices(minChoices);
        question.setMaxChoices(maxChoices);
        question.setElection(election);

        List<Option> options = new ArrayList<>();
        for (String optionText : optionTexts) {
            Option option = new Option();
            option.setText(optionText);
            option.setQuestion(question);
            options.add(option);
        }
        question.setOptions(options);
        return question;
    }

    /**
     * Buildsvoters with predictable demo emails and a random fingerprint each.
     *
     * @param election election to build the voters for
     * @param emailPrefix prefix of the voter mail
     * @param count amount of voters for the election
     * @param status status the voters should receive
     * @return the list of Voters
     */
    private List<Voter> buildVoters(Election election, String emailPrefix, int count, VoterStatus status) {
        List<Voter> voters = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            Voter voter = new Voter();
            voter.setElection(election);
            voter.setEmail(emailPrefix + ".voter" + i + "@example.com");
            voter.setStatus(status);
            voter.setVoterFingerprint(randomFingerprint());
            voters.add(voter);
        }
        return voters;
    }

    private String randomFingerprint() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private void saveWithKey(Election election) {
        saveWithKey(election, 0);
    }

    /**
     * Generates an ElGamal keypair (private key r, public key g^r mod p).
     * Stores the public key on the election, optionally casts encrypted ballots so its results can be
     * viewed, persists it and remembers the private key for the secret key dump.
     *
     * @param election the election to persist
     * @param numBallots how many encrypted ballots to cast (0 for none)
     */
    private void saveWithKey(Election election, int numBallots) {
        BigInteger privateKey = randomPrivateKey();
        BigInteger publicKey = CryptoConstants.valG.modPow(privateKey, CryptoConstants.valP);
        election.setPublicKey(publicKey.toString());

        if (numBallots > 0) {
            election.setEncryptedBallots(castBallots(election, publicKey, numBallots));
        }

        Election saved = electionRepository.save(election);

        secretKeyLines.add("Election " + saved.getId() + " - \"" + saved.getTitle() + "\" [" + saved.getStatus() + "]"
            + System.lineSeparator() + "  privateKey: " + privateKey
            + System.lineSeparator() + "  publicKey:  " + publicKey
            + System.lineSeparator());
        LOGGER.info("generated election {} ({})", saved.getId(), saved.getTitle());
    }

    /**
     * Returns a random 8-digit private key (10000000 - 99999999). This is not secure, but it keeps
     * the demo keys short and easy to copy/paste when viewing the generated election results.
     */
    private BigInteger randomPrivateKey() {
        return BigInteger.valueOf(10000000L + secureRandom.nextInt(90000000));
    }

    /**
     * Builds {@code numBallots} encrypted ballots, each one randomly voting on every question
     * using multiplicative ElGamal (x = g^r mod p, y = h^r * g^m mod p), just like the frontend.
     */
    private List<EncryptedBallotEntity> castBallots(Election election, BigInteger publicKey, int numBallots) {
        List<EncryptedBallotEntity> ballots = new ArrayList<>();
        for (int i = 0; i < numBallots; i++) {
            EncryptedBallotEntity ballot = new EncryptedBallotEntity();
            ballot.setElection(election);
            ballot.setVoterToken(randomFingerprint());

            List<EncryptedVoteEntity> votes = new ArrayList<>();
            for (Question question : election.getQuestions()) {
                List<Option> options = question.getOptions();
                List<Integer> chosen = pickChoices(question, options.size());
                for (int j = 0; j < options.size(); j++) {
                    BigInteger message = chosen.contains(j) ? BigInteger.ONE : BigInteger.ZERO;
                    BigInteger[] ciphertext = encryptVote(message, publicKey);
                    votes.add(new EncryptedVoteEntity(ballot, options.get(j),
                        ciphertext[0].toString(), ciphertext[1].toString()));
                }
            }
            ballot.setVotes(votes);
            ballots.add(ballot);
        }
        return ballots;
    }

    /**
     * Randomly selects which option indices a ballot votes for: a single random option for
     * SINGLE_CHOICE, or between minChoices and maxChoices distinct options for MULTIPLE_CHOICE.
     */
    private List<Integer> pickChoices(Question question, int optionCount) {
        int max = question.getType() == QuestionType.SINGLE_CHOICE
            ? 1 : Math.min(question.getMaxChoices(), optionCount);
        int min = question.getType() == QuestionType.SINGLE_CHOICE
            ? 1 : Math.max(1, question.getMinChoices());
        int amount = min + secureRandom.nextInt(max - min + 1);
        if (question.getType().equals(QuestionType.MULTIPLE_CHOICE) && amount > 3) {
            amount = (int) (amount / 1.2f);
        }

        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < optionCount; i++) {
            indices.add(i);
        }
        return indices.subList(0, amount);
    }

    /**
     * Encrypts a single vote value (0 or 1) under the election public key h, returning {x, y}.
     */
    private BigInteger[] encryptVote(BigInteger message, BigInteger publicKey) {
        BigInteger p = CryptoConstants.valP;
        BigInteger g = CryptoConstants.valG;
        BigInteger q = CryptoConstants.valQ;

        BigInteger r;
        do {
            r = new BigInteger(q.bitLength(), secureRandom);
        } while (r.compareTo(q) >= 0 || r.signum() == 0);

        BigInteger x = g.modPow(r, p);
        BigInteger y = publicKey.modPow(r, p).multiply(g.modPow(message, p)).mod(p);
        return new BigInteger[]{x, y};
    }

    private void writeSecretKeyFile() {
        Path file = Path.of(SECRET_KEY_FILE);
        String header = "datagen secret keys" + System.lineSeparator()
            + "Keep these private keys to decrypt the generated election results." + System.lineSeparator()
            + "=========================================================" + System.lineSeparator()
            + System.lineSeparator();
        try {
            Files.writeString(file, header + String.join(System.lineSeparator(), secretKeyLines),
                StandardCharsets.UTF_8);
            LOGGER.info("wrote datagen secret keys to {}", file.toAbsolutePath());
        } catch (IOException e) {
            LOGGER.error("could not write datagen secret key file {}", file.toAbsolutePath(), e);
        }
    }
}

// AI Disclosure: cast ballot and its helper methods were written with help of ai.
// Prompt: make sure at least 5 voters voted so we can see results once decrypted.
// The prompt also refined this line: BigInteger publicKey = CryptoConstants.valG.modPow(privateKey, CryptoConstants.valP);