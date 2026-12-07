import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.*;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class GymWindowTest {
    private final String id = "UI-" + UUID.randomUUID();
    private GymManagementGUI window;

    @BeforeEach
    void openWindow() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Swing window tests require a display");
        onScreen(() -> {
            window = new GymManagementGUI();
            window.setVisible(true);
            return null;
        });
    }

    @AfterEach
    void closeWindow() throws Exception {
        if (window != null) {
            onScreen(() -> {
                window.dispose();
                GymDatabase.getInstance().getMembers().removeIf(member -> id.equals(member.getId()));
                return null;
            });
        }
    }

    @Test
    void emptyNameShowsErrorInForm() throws Exception {
        JDialog form = openDialog("Register member", "Register member");
        onScreen(() -> {
            field(form, "Member ID").setText(id);
            field(form, "Age").setText("23");
            form.getRootPane().getDefaultButton().doClick();
            assertTrue(form.isShowing());
            control(form, JLabel.class, label -> "Enter a member ID and full name.".equals(label.getText()));
            return null;
        });
    }

    @Test
    void registeredVipAppearsInReport() throws Exception {
        JDialog registration = openDialog("Register member", "Register member");
        onScreen(() -> {
            field(registration, "Member ID").setText(id);
            field(registration, "Full name").setText("Amina");
            field(registration, "Age").setText("23");
            registration.getRootPane().getDefaultButton().doClick();
            assertFalse(registration.isShowing());
            button(window, "Members").doClick();
            JTable directory = control(window, JTable.class, table -> true);
            int row = memberRow(directory);
            directory.setRowSelectionInterval(row, row);
            return null;
        });

        JDialog assignment = openDialog("Assign membership", "Assign membership");
        onScreen(() -> {
            JComboBox<?> plans = (JComboBox<?>) input(assignment, "Plan");
            plans.setSelectedIndex(1);
            assignment.getRootPane().getDefaultButton().doClick();
            assertFalse(assignment.isShowing());
            button(window, "Reports").doClick();
            JComboBox<?> groups = (JComboBox<?>) input(window, "Group");
            groups.setSelectedItem("VIP Platinum");
            JTable report = control(window, JTable.class, table -> true);
            int row = memberRow(report);
            assertEquals("Amina", report.getValueAt(row, report.getColumn("Member").getModelIndex()));
            assertEquals("VIP Platinum", report.getValueAt(row, report.getColumn("Membership").getModelIndex()));
            return null;
        });
    }

    private int memberRow(JTable table) {
        int column = table.getColumn("ID").getModelIndex();
        for (int row = 0; row < table.getRowCount(); row++) {
            if (id.equals(table.getValueAt(row, column))) {
                return row;
            }
        }
        throw new AssertionError("Missing test member in table: " + id);
    }

    private JDialog openDialog(String buttonText, String title) throws Exception {
        JButton opener = onScreen(() -> button(window, buttonText));
        // Modal dialogs keep processing Swing events while the opening click waits.
        SwingUtilities.invokeLater(opener::doClick);
        return onScreen(() -> {
            for (Window child : window.getOwnedWindows()) {
                if (child instanceof JDialog && child.isShowing() && title.equals(((JDialog) child).getTitle())) {
                    return (JDialog) child;
                }
            }
            throw new AssertionError("Missing dialog: " + title);
        });
    }

    private static JButton button(Container root, String text) {
        return control(root, JButton.class, button -> text.equals(button.getText()));
    }

    private static JTextField field(Container root, String label) {
        return (JTextField) input(root, label);
    }

    private static Component input(Container root, String label) {
        return control(root, JLabel.class, item -> label.equals(item.getText())).getLabelFor();
    }

    private static <T> T control(Container root, Class<T> type, Predicate<T> matches) {
        T result = find(root, type, matches);
        assertNotNull(result, "Missing visible " + type.getSimpleName());
        return result;
    }

    private static <T> T find(Container root, Class<T> type, Predicate<T> matches) {
        for (Component component : root.getComponents()) {
            if (!component.isShowing()) continue;
            if (type.isInstance(component) && matches.test(type.cast(component))) return type.cast(component);
            if (component instanceof Container) {
                T nested = find((Container) component, type, matches);
                if (nested != null) return nested;
            }
        }
        return null;
    }

    private static <T> T onScreen(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }
                                  }
