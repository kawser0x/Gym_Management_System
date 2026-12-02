import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MemberBuilderTest {
    private final Member member = new Member.Builder("M001", "kawser").setAge(23).build();

    @Test
    void builderPreservesMemberIdAndName() {
        assertEquals("M001", member.getId());
        assertEquals("kawser", member.getName());
    }
}
