import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class CommandMockitoTest {
    @Test
    void executeAddsMember() {
        GymDatabase database = mock(GymDatabase.class);
        Member member = new Member.Builder("C001", "Amina").build();
        Command command = new RegisterMemberCommand(member, database);
        verifyNoInteractions(database);

        command.execute();

        verify(database).addMember(member);
    }

    @Test
    void undoRemovesMember() {
        GymDatabase database = mock(GymDatabase.class);
        Member member = new Member.Builder("C002", "Rahim").build();
        Command command = new RegisterMemberCommand(member, database);

        command.execute();
        command.undo();

        InOrder order = inOrder(database);
        order.verify(database).addMember(member);
        order.verify(database).removeMember(member);
    }

    @Test
    void runsCommand() {
        CommandInvoker invoker = new CommandInvoker();
        Command command = mock(Command.class);

        invoker.executeCommand(command);

        verify(command).execute();
        verify(command, never()).undo();
    }

    @Test
    void undoesLastCommandFirst() {
        CommandInvoker invoker = new CommandInvoker();
        Command first = mock(Command.class);
        Command second = mock(Command.class);
        invoker.executeCommand(first);
        invoker.executeCommand(second);

        invoker.undoLastCommand();
        invoker.undoLastCommand();
        invoker.undoLastCommand(); // The history is now empty.

        InOrder order = inOrder(first, second);
        order.verify(first).execute();
        order.verify(second).execute();
        order.verify(second).undo();
        order.verify(first).undo();
        order.verifyNoMoreInteractions();
    }
}
