package at.ac.tuwien.sepr.groupphase.backend.config.properties;

import at.ac.tuwien.sepr.groupphase.backend.config.SecurityPropertiesConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * This configuration class offers all necessary security properties in an immutable manner.
 */
@Component
public class SecurityProperties {

    private static final Logger log = LoggerFactory.getLogger(SecurityProperties.class);

    private final SecurityPropertiesConfig.Auth auth;
    private final SecurityPropertiesConfig.Jwt jwt;
    private final SecurityPropertiesConfig.Password password;
    private final SecurityPropertiesConfig.LoginAttempts loginAttempts;

    public SecurityProperties(SecurityPropertiesConfig.Auth auth,
                              SecurityPropertiesConfig.Jwt jwt,
                              SecurityPropertiesConfig.Password password,
                              SecurityPropertiesConfig.LoginAttempts loginAttempts) {
        this.auth = auth;
        this.jwt = jwt;
        this.password = password;
        this.loginAttempts = loginAttempts;
    }

    public String getAuthHeader() {
        log.trace("getAuthHeader()");
        return auth.getHeader();
    }

    public String getAuthTokenPrefix() {
        log.trace("getAuthTokenPrefix()");
        return auth.getPrefix();
    }

    public String getLoginUri() {
        log.trace("getLoginUri()");
        return auth.getLoginUri();
    }

    public String getJwtSecret() {
        log.trace("getJwtSecret()");
        return jwt.getSecret();
    }

    public String getJwtType() {
        log.trace("getJwtType()");
        return jwt.getType();
    }

    public String getJwtIssuer() {
        log.trace("getJwtIssuer()");
        return jwt.getIssuer();
    }

    public String getJwtAudience() {
        log.trace("getJwtAudience()");
        return jwt.getAudience();
    }

    public Long getJwtExpirationTime() {
        log.trace("getJwtExpirationTime()");
        return jwt.getExpirationTime();
    }

    public Integer getBcryptStrength() {
        log.trace("getBcryptStrength()");
        return Math.max(4, password.getBcryptStrength());
    }

    public Integer getMaxFailedLoginAttempts() {
        log.trace("getMaxFailedLoginAttempts()");
        return Math.max(1, loginAttempts.getMaxFailedAttempts());
    }

    public Long getLoginLockDurationSeconds() {
        log.trace("getLoginLockDurationSeconds()");
        return Math.max(1L, loginAttempts.getLockDurationSeconds());
    }
}
