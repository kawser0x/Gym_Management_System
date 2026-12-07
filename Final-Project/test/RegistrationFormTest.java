import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RegistrationFormTest {
    @Test
    void acceptsMemberDetailsWithSpaces() {
        Member member = GymManagementGUI.registration(" R001 ", " Amina ", " 1 ", Collections.emptyList());

        assertEquals("R001", member.getId());
        assertEquals("Amina", member.getName());
        assertEquals(1, member.getAge());
    }

    @ParameterizedTest
    @CsvSource({"'   ', Amina", "R001, '   '"})
    void requiresIdAndName(String id, String name) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> GymManagementGUI.registration(id, name, "24", Collections.emptyList()));

        assertEquals("Enter a member ID and full name.", error.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "-1", "2.5", "abc", "2147483648"})
    void rejectsInvalidAge(String age) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> GymManagementGUI.registration("R001", "Amina", age, Collections.emptyList()));

        assertEquals("Enter a positive whole number for age.", error.getMessage());
    }

    @Test
    void rejectsAgeBelowMinimum() {
        assertThrows(IllegalArgumentException.class,
                () -> GymManagementGUI.registration("R001", "Amina", "0", Collections.emptyList()));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    void acceptsAgeAtAndAboveMinimum(int age) {
        Member member = GymManagementGUI.registration("R001", "Amina", String.valueOf(age), Collections.emptyList());
        assertEquals(age, member.getAge());
    }

    @Test
    void rejectsExistingId() {
        Member existing = new Member.Builder("R001", "Amina").build();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> GymManagementGUI.registration(" R001 ", "Rahim", "27", Collections.singletonList(existing)));

        assertEquals("This member ID is already registered.", error.getMessage());
    }
}
