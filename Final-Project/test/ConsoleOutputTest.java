import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class ConsoleOutputTest {
    @ParameterizedTest
    @MethodSource("reportGroups")
    void groupsMemberByPlan(Membership plan, String group) {
        Member member = new Member.Builder("M001", "Kawser").build();
        member.setActiveMembership(plan);
        GroupByPlanStrategy strategy = new GroupByPlanStrategy();

        String report = captureOutput(() -> strategy.display(Collections.singletonList(member)));

        String expected = ">>> " + group + "\n   - Kawser (ID: M001)\n";
        assertTrue(report.contains(expected), report);
    }

    static Stream<Arguments> reportGroups() {
        return Stream.of(
                arguments(new MonthlyPlan(), "Monthly Basic"),
                arguments(new VIPPlan(), "VIP Platinum"),
                arguments(null, "None")
        );
    }

    @Test
    void emptyReportShowsAllGroups() {
        GroupByPlanStrategy strategy = new GroupByPlanStrategy();

        String report = captureOutput(() -> strategy.display(Collections.emptyList()));

        assertTrue(report.contains(">>> Monthly Basic\n   (No members found)"), report);
        assertTrue(report.contains(">>> VIP Platinum\n   (No members found)"), report);
        assertTrue(report.contains(">>> None\n   (No members found)"), report);
    }

    @Test
    void countsMembersAndPlans() {
        GymDatabase database = GymDatabase.getInstance();
        List<Member> members = database.getMembers();
        int totalBefore = members.size();
        long activeBefore = members.stream()
                .filter(member -> member.getActiveMembership() != null)
                .count();
        Member active = new Member.Builder("S001", "Amina").build();
        Member withoutPlan = new Member.Builder("S002", "Rahim").build();
        active.setActiveMembership(new MonthlyPlan());

        try {
            database.addMember(active);
            database.addMember(withoutPlan);

            String stats = captureOutput(database::showStats);

            assertTrue(stats.contains("Total Members Registered: " + (totalBefore + 2) + "\n"), stats);
            assertTrue(stats.contains("Active Memberships: " + (activeBefore + 1) + "\n"), stats);
        } finally {
            database.removeMember(active);
            database.removeMember(withoutPlan);
        }
    }

    @ParameterizedTest
    @MethodSource("notifications")
    void printsWelcomeMessage(MemberObserver observer, String expected) {
        Member member = new Member.Builder("N001", "Amina").build();

        String output = captureOutput(() -> observer.update(member));

        assertEquals(expected, output.trim());
    }

    static Stream<Arguments> notifications() {
        return Stream.of(
                arguments(new EmailNotification(), "[EMAIL] Sending welcome email to: Amina"),
                arguments(new SMSNotification(), "[SMS] Sending welcome text to: Amina")
        );
    }

    private static String captureOutput(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (PrintStream capture = new PrintStream(output)) {
            System.setOut(capture);
            action.run();
        } finally {
            System.setOut(original);
        }
        return output.toString().replace("\r\n", "\n");
    }
}
