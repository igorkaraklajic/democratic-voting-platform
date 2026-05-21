package at.ac.tuwien.sepr.groupphase.backend.dto;

public record SecretKeyDto(
    String id,
    int xcoordinate,
    int nguardians,
    int quorum
) {
}
