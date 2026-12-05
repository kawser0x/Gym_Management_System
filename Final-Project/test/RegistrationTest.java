import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistrationTest {
    private final GymDatabase database = GymDatabase.getInstance();
    private final Member first = new Member.Builder("R001", "Amina").setAge(24).build();
    private final Member second = new Member.Builder("R002", "Rahim").setAge(27).build();

    @AfterEach
    void cleanUp() {
        database.removeMember(first);
        database.removeMember(second);
    }

    @Test
    void usesOneDatabase() {
        assertSame(database, GymDatabase.getInstance());
    }
}
