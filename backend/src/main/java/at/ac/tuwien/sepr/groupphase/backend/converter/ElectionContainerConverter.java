package at.ac.tuwien.sepr.groupphase.backend.converter;

import at.ac.tuwien.sepr.groupphase.backend.ElectionContainer;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class ElectionContainerConverter implements AttributeConverter<ElectionContainer, String> {
    @Override
    public String convertToDatabaseColumn(ElectionContainer electionContainer) {
        if (electionContainer == null) {
            return null;
        }
        return electionContainer.toJson();
    }

    @Override
    public ElectionContainer convertToEntityAttribute(String string) {
        if (string == null || string.trim().isEmpty()) {
            return null;
        }
        return ElectionContainer.fromJson(string);
    }
}
