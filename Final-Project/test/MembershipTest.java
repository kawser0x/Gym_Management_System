import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
