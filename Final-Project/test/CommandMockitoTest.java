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
}
