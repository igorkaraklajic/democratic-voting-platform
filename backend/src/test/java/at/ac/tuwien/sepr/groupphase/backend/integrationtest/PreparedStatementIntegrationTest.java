package at.ac.tuwien.sepr.groupphase.backend.integrationtest;

import at.ac.tuwien.sepr.groupphase.backend.repository.UserRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.VerificationCodeRepository;
import at.ac.tuwien.sepr.groupphase.backend.repository.VoterRepository;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@Import(PreparedStatementIntegrationTest.SqlCaptureConfiguration.class)
class PreparedStatementIntegrationTest {

    private static final String SQL_INJECTION_PAYLOAD = "x') OR 1 = 1 --";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VerificationCodeRepository verificationCodeRepository;

    @Autowired
    private VoterRepository voterRepository;

    @Autowired
    private CapturingStatementInspector statementInspector;

    @BeforeEach
    void clearCapturedStatements() {
        statementInspector.clear();
    }

    @Test
    void userEmailLookupBindsInputAsParameter() {
        assertInputIsBound(() ->
            userRepository.findByEmailIgnoreCase(SQL_INJECTION_PAYLOAD));
    }

    @Test
    void userEmailExistenceCheckBindsInputAsParameter() {
        assertInputIsBound(() ->
            userRepository.existsByEmailIgnoreCase(SQL_INJECTION_PAYLOAD));
    }

    @Test
    void verificationCodeLookupBindsInputAsParameter() {
        assertInputIsBound(() ->
            verificationCodeRepository.findByCode(SQL_INJECTION_PAYLOAD));
    }

    @Test
    void voterFingerprintLookupBindsInputAsParameter() {
        assertInputIsBound(() ->
            voterRepository.findByVoterFingerprint(SQL_INJECTION_PAYLOAD));
    }

    @Test
    void votingTokenLookupBindsInputAsParameter() {
        assertInputIsBound(() ->
            voterRepository.findByVotingToken(SQL_INJECTION_PAYLOAD));
    }

    private void assertInputIsBound(Runnable repositoryCall) {
        repositoryCall.run();

        List<String> selectStatements = statementInspector.getSqlStatements().stream()
            .filter(sql -> sql.stripLeading()
                .toLowerCase(Locale.ROOT)
                .startsWith("select"))
            .toList();

        assertAll(
            () -> assertFalse(
                selectStatements.isEmpty(),
                "Expected Hibernate to execute a SELECT statement"
            ),
            () -> assertTrue(
                selectStatements.stream().allMatch(sql -> sql.contains("?")),
                "Expected every SELECT statement to contain a bound parameter placeholder"
            ),
            () -> assertTrue(
                selectStatements.stream()
                    .noneMatch(sql -> sql.contains(SQL_INJECTION_PAYLOAD)),
                "User input must never be embedded in SQL"
            )
        );
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class SqlCaptureConfiguration {

        @Bean
        CapturingStatementInspector statementInspector() {
            return new CapturingStatementInspector();
        }

        @Bean
        HibernatePropertiesCustomizer statementInspectorCustomizer(
            CapturingStatementInspector inspector
        ) {
            return properties -> properties.put(
                "hibernate.session_factory.statement_inspector",
                inspector
            );
        }
    }

    static class CapturingStatementInspector implements StatementInspector {

        private final List<String> sqlStatements =
            new CopyOnWriteArrayList<>();

        @Override
        public String inspect(String sql) {
            sqlStatements.add(sql);
            return sql;
        }

        List<String> getSqlStatements() {
            return List.copyOf(sqlStatements);
        }

        void clear() {
            sqlStatements.clear();
        }
    }
}