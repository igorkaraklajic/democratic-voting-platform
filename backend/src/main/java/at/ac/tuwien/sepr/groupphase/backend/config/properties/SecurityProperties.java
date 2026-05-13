package at.ac.tuwien.sepr.groupphase.backend.config.properties;

import at.ac.tuwien.sepr.groupphase.backend.config.SecurityPropertiesConfig;
import org.springframework.stereotype.Component;

/**
 * This configuration class offers all necessary security properties in an immutable manner.
 */
@Component
public class SecurityProperties {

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
        return auth.getHeader();
    }

    public String getAuthTokenPrefix() {
        return auth.getPrefix();
    }

    public String getLoginUri() {
        return auth.getLoginUri();
    }

    public String getJwtSecret() {
        return jwt.getSecret();
    }

    public String getJwtType() {
        return jwt.getType();
    }

    public String getJwtIssuer() {
        return jwt.getIssuer();
    }

    public String getJwtAudience() {
        return jwt.getAudience();
    }

    public Long getJwtExpirationTime() {
        return jwt.getExpirationTime();
    }

    public Integer getBcryptStrength() {
        return Math.max(4, password.getBcryptStrength());
    }

    public Integer getMaxFailedLoginAttempts() {
        return Math.max(1, loginAttempts.getMaxFailedAttempts());
    }

    public Long getLoginLockDurationSeconds() {
        return Math.max(1L, loginAttempts.getLockDurationSeconds());
    }
}
