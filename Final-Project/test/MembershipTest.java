import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MembershipTest {
    @ParameterizedTest
    @CsvSource({
            "1, Monthly Basic, 50.0, 30",
            "2, VIP Platinum, 120.0, 90"
    })
    void factoryReturnsExpectedPlan(int planCode, String name, double price, int days) {
        Membership plan = MembershipFactory.getMembership(planCode);

        assertEquals(name, plan.getPlanName());
        assertEquals(price, plan.getPrice(), 0.001);
        assertEquals(days, plan.getDurationInDays());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 3})
    void factoryReturnsNullForUnsupportedCode(int planCode) {
        assertNull(MembershipFactory.getMembership(planCode));
    }

    @ParameterizedTest
    @CsvSource({
            "1, Monthly Basic + Personal Trainer, 80.0",
            "2, VIP Platinum + Personal Trainer, 150.0"
    })
    void trainerUpdatesPlanNameAndPrice(int planCode, String name, double price) {
        Membership basePlan = MembershipFactory.getMembership(planCode);
        Membership plan = new PersonalTrainerDecorator(basePlan);

        assertEquals(name, plan.getPlanName());
        assertEquals(price, plan.getPrice(), 0.001);
        assertEquals(basePlan.getDurationInDays(), plan.getDurationInDays());
    }

    @ParameterizedTest
    @CsvSource({
            "1, Monthly Basic + Locker Access, 60.0",
            "2, VIP Platinum + Locker Access, 130.0"
    })
    void lockerUpdatesPlanNameAndPrice(int planCode, String name, double price) {
        Membership basePlan = MembershipFactory.getMembership(planCode);
        Membership plan = new LockerDecorator(basePlan);

        assertEquals(name, plan.getPlanName());
        assertEquals(price, plan.getPrice(), 0.001);
        assertEquals(basePlan.getDurationInDays(), plan.getDurationInDays());
    }

    @ParameterizedTest
    @CsvSource({
            "1, Monthly Basic + Personal Trainer + Locker Access, 90.0",
            "2, VIP Platinum + Personal Trainer + Locker Access, 160.0"
    })
    void bothAddOnsCombineTheirFees(int planCode, String name, double price) {
        Membership basePlan = MembershipFactory.getMembership(planCode);
        Membership plan = new LockerDecorator(new PersonalTrainerDecorator(basePlan));

        assertEquals(name, plan.getPlanName());
        assertEquals(price, plan.getPrice(), 0.001);
        assertEquals(basePlan.getDurationInDays(), plan.getDurationInDays());
    }

    @Test
    void trainerUsesTheWrappedMembershipPrice() {
        Membership basePlan = mock(Membership.class);
        when(basePlan.getPrice()).thenReturn(75.0);
        Membership plan = new PersonalTrainerDecorator(basePlan);

        assertEquals(105.0, plan.getPrice(), 0.001);
        verify(basePlan).getPrice();
    }
}
