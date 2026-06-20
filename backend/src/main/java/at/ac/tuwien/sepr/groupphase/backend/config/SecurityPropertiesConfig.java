package at.ac.tuwien.sepr.groupphase.backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SecurityPropertiesConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityPropertiesConfig.class);

    @Bean
    @ConfigurationProperties(prefix = "security.auth")
    protected Auth auth() {
        log.trace("auth()");
        return new Auth();
    }

    @Bean
    @ConfigurationProperties(prefix = "security.jwt")
    protected Jwt jwt() {
        log.trace("jwt()");
        return new Jwt();
    }

    @Bean
    @ConfigurationProperties(prefix = "security.password")
    protected Password password() {
        log.trace("password()");
        return new Password();
    }

    @Bean
    @ConfigurationProperties(prefix = "security.login-attempts")
    protected LoginAttempts loginAttempts() {
        log.trace("loginAttempts()");
        return new LoginAttempts();
    }

    public static class Auth {
        private String header;
        private String prefix;
        private String loginUri;

        public String getHeader() {
            return header;
        }

        public void setHeader(String header) {
            this.header = header;
        }

        public String getPrefix() {
            return prefix;
        }

        public void setPrefix(String prefix) {
            this.prefix = prefix;
        }

        public String getLoginUri() {
            return loginUri;
        }

        public void setLoginUri(String loginUri) {
            this.loginUri = loginUri;
        }
    }

    public static class Jwt {
        private String secret;
        private String type;
        private String issuer;
        private String audience;
        private Long expirationTime;

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public String getIssuer() {
            return issuer;
        }

        public void setIssuer(String issuer) {
            this.issuer = issuer;
        }

        public String getAudience() {
            return audience;
        }

        public void setAudience(String audience) {
            this.audience = audience;
        }

        public Long getExpirationTime() {
            return expirationTime;
        }

        public void setExpirationTime(Long expirationTime) {
            this.expirationTime = expirationTime;
        }
    }

    public static class Password {
        private Integer bcryptStrength = 12;

        public Integer getBcryptStrength() {
            return bcryptStrength;
        }

        public void setBcryptStrength(Integer bcryptStrength) {
            this.bcryptStrength = bcryptStrength;
        }
    }

    public static class LoginAttempts {
        private Integer maxFailedAttempts = 3;
        private Long lockDurationSeconds = 900L;

        public Integer getMaxFailedAttempts() {
            return maxFailedAttempts;
        }

        public void setMaxFailedAttempts(Integer maxFailedAttempts) {
            this.maxFailedAttempts = maxFailedAttempts;
        }

        public Long getLockDurationSeconds() {
            return lockDurationSeconds;
        }

        public void setLockDurationSeconds(Long lockDurationSeconds) {
            this.lockDurationSeconds = lockDurationSeconds;
        }
    }
}
