import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemberTest {
    private final Member member = new Member.Builder("M001", "kawser").setAge(23).build();

    @Test
    void builderPreservesMemberIdAndName() {
        assertEquals("M001", member.getId());
        assertEquals("kawser", member.getName());

        Member tonmoy = new Member.Builder("M002", "Tonmoy").build();
        assertEquals("M002", tonmoy.getId());
        assertEquals("Tonmoy", tonmoy.getName());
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

    @Test
    void changingMembershipReplacesThePreviousPlan() {
        member.setActiveMembership(new MonthlyPlan());
        Membership newPlan = new VIPPlan();

        member.setActiveMembership(newPlan);

        assertSame(newPlan, member.getActiveMembership());
    }

    @Test
    void memberDetailsShowAgeAndNoPlanForNewMember() {
        String details = member.toString();

        assertTrue(details.contains("Age: 23"), details);
        assertTrue(details.contains("Plan: None"), details);
    }

    @Test
    void memberDetailsShowDecoratedPlan() {
        member.setActiveMembership(new LockerDecorator(new VIPPlan()));

        String details = member.toString();

        assertTrue(details.contains("Plan: VIP Platinum + Locker Access"), details);
    }
}
