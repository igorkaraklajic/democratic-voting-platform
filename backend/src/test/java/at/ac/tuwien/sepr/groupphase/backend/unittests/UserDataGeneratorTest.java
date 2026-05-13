package at.ac.tuwien.sepr.groupphase.backend.unittests;

import at.ac.tuwien.sepr.groupphase.backend.datagenerator.UserDataGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

import static org.junit.jupiter.api.Assertions.*;

public class UserDataGeneratorTest {

    @Test
    public void userDataGeneratorIsOnlyActiveForGenerateDataProfile() {
        Profile profile = UserDataGenerator.class.getAnnotation(Profile.class);

        assertAll(
            () -> assertNotNull(profile),
            () -> assertArrayEquals(new String[]{"generateData"}, profile.value())
        );
    }
}
