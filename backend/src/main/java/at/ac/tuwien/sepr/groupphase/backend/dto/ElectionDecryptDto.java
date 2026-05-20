package at.ac.tuwien.sepr.groupphase.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import electionguard.keyceremony.KeyCeremonyTrustee;
import jakarta.validation.constraints.NotNull;

public record ElectionDecryptDto(
    @NotNull
    Long adminId,
    @NotNull
    @JsonProperty("election_id")
    Long electionId,
    @NotNull
    KeyCeremonyTrustee secretKey
) {
}
