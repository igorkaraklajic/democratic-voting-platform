package at.ac.tuwien.sepr.groupphase.backend.dto.login;

import java.util.Objects;

public class UserRegistrationResponseDto {

    private Long id;
    private String email;

    public UserRegistrationResponseDto() {
    }

    public UserRegistrationResponseDto(Long id, String email) {
        this.id = id;
        this.email = email;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof UserRegistrationResponseDto that)) {
            return false;
        }
        return Objects.equals(id, that.id)
            && Objects.equals(email, that.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, email);
    }

    @Override
    public String toString() {
        return "UserRegistrationResponseDto{"
            + "electionId=" + id
            + ", email='" + email + '\''
            + '}';
    }
}
