import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MemberTest {
    private final Member member = new Member.Builder("M001", "kawser").setAge(23).build();

    @Test
    void builderPreservesMemberIdAndName() {
        assertEquals("M001", member.getId());
        assertEquals("kawser", member.getName());

        assertEquals("M002", member.getId());
        assertEquals("Tonmoy", member.getName());
    }

    @Test
    void newMemberHasNoActiveMembership() {
        assertNull(member.getActiveMembership());
    }

    @Test
    void settingMembershipStoresTheSelectedPlan() {
        Membership plan = new MonthlyPlan();

        member.setActiveMembership(plan);

        assertSame(plan, member.getActiveMembership());
    }
    
}
