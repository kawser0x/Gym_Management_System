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

    @Test
    void removesOneMember() {
        database.addMember(first);
        database.addMember(second);

        database.removeMember(first);

        assertFalse(database.getMembers().contains(first));
        assertTrue(database.getMembers().contains(second));
    }

    @Test
    void undoRemovesRegistration() {
        CommandInvoker invoker = new CommandInvoker();
        Command register = new RegisterMemberCommand(first, database);

        invoker.executeCommand(register);
        assertTrue(database.getMembers().contains(first));

        invoker.undoLastCommand();
        assertFalse(database.getMembers().contains(first));
    }

    @Test
    void undoRemovesLastMember() {
        CommandInvoker invoker = new CommandInvoker();
        invoker.executeCommand(new RegisterMemberCommand(first, database));
        invoker.executeCommand(new RegisterMemberCommand(second, database));

        invoker.undoLastCommand();

        assertFalse(database.getMembers().contains(second));
        assertTrue(database.getMembers().contains(first));
    }

    @Test
    void addsMember() {
        database.addMember(first);

        assertTrue(database.getMembers().contains(first));
    }
}
