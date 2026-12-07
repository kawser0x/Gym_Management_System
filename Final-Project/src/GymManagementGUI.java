import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public class GymManagementGUI extends JFrame {
    private static final Membership MONTHLY = MembershipFactory.getMembership(1);
    private static final Membership VIP = MembershipFactory.getMembership(2);
    private static final String NO_PLAN = "No plan";
    private static final String[] PLAN_GROUPS = {MONTHLY.getPlanName(), VIP.getPlanName(), NO_PLAN};
    private static final Color[] PLAN_COLORS = {
            new Color(107, 151, 56), new Color(94, 80, 154), new Color(135, 146, 132)
    };

    private final GymDatabase database = GymDatabase.getInstance();
    private final CommandInvoker invoker = new CommandInvoker();
    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pages = GymUi.clear(pageLayout);
    private final Map<Page, JButton> navigation = new EnumMap<>(Page.class);
    private final JLabel pageTitle = GymUi.label("", 29, true, GymUi.INK);
    private final JLabel status = GymUi.label("", 13, true, GymUi.FOREST);
    private final JLabel totalMembers = GymUi.label("0", 30, true, GymUi.INK);
    private final JLabel activeMembers = GymUi.label("0", 30, true, GymUi.INK);
    private final JLabel unassignedMembers = GymUi.label("0", 30, true, GymUi.INK);
    private final List<PlanBreakdown> breakdowns = new ArrayList<>();
    private final MemberTable recent = new MemberTable(true, "No members registered yet");
    private final MemberTable directory = new MemberTable(false, "No members registered yet");
    private final MemberTable report = new MemberTable(false, "No members in this group");
    private final JComboBox<String> reportFilter = new JComboBox<>(PLAN_GROUPS);
    private final JButton undo = sidebarButton("Undo registration", GymUi.Glyph.UNDO, this::undoRegistration);

    private enum Page {
        DASHBOARD("Dashboard", GymUi.Glyph.DASHBOARD),
        MEMBERS("Members", GymUi.Glyph.MEMBERS),
        MEMBERSHIPS("Memberships", GymUi.Glyph.CARD),
        REPORTS("Reports", GymUi.Glyph.REPORT);

        private final String title;
        private final GymUi.Glyph icon;

        Page(String title, GymUi.Glyph icon) {
            this.title = title;
            this.icon = icon;
        }
    }

    public GymManagementGUI() {
        super("Titan Gym Management");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel shell = new JPanel(new BorderLayout());
        shell.add(createSidebar(), BorderLayout.WEST);
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(GymUi.BACKGROUND);
        main.add(createHeader(), BorderLayout.NORTH);
        main.add(pages, BorderLayout.CENTER);
        status.setBorder(GymUi.padding(8, 28, 10, 28));
        status.setIcon(GymUi.Glyph.CHECK.at(16));
        status.setIconTextGap(7);
        status.setVisible(false);
        main.add(status, BorderLayout.SOUTH);
        shell.add(main, BorderLayout.CENTER);
        setContentPane(shell);

        pages.add(scroll(dashboard()), Page.DASHBOARD.name());
        pages.add(scroll(membersPage()), Page.MEMBERS.name());
        pages.add(scroll(membershipsPage()), Page.MEMBERSHIPS.name());
        pages.add(scroll(reportsPage()), Page.REPORTS.name());

        database.addObserver(member -> {
            refreshData();
            notifyUser("Registered " + member.getName() + ".");
        });
        database.addObserver(new EmailNotification());
        database.addObserver(new SMSNotification());
        refreshData();
        showPage(Page.DASHBOARD);

        Rectangle available = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(850, available.width), Math.min(585, available.height)));
        setSize(Math.min(1232, available.width - 24), Math.min(800, available.height - 16));
        setLocationRelativeTo(null);
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(GymUi.SIDEBAR);
        sidebar.setPreferredSize(new Dimension(214, 0));
        sidebar.setBorder(GymUi.padding(21, 15, 16, 15));

        JPanel top = GymUi.column();
        JPanel brand = GymUi.clear(new BorderLayout(10, 0));
        GymUi.Card mark = new GymUi.Card(new GridBagLayout(), GymUi.LIME, null, 13);
        mark.setPreferredSize(new Dimension(38, 38));
        mark.add(GymUi.icon(GymUi.Glyph.GYM, 23, GymUi.INK));
        brand.add(mark, BorderLayout.WEST);
        brand.add(GymUi.label("TITAN GYM", 17, true, Color.WHITE), BorderLayout.CENTER);
        brand.setBorder(GymUi.padding(0, 7, 0, 0));
        GymUi.fixedHeight(brand, 38);
        GymUi.addRow(top, brand);
        top.add(Box.createVerticalStrut(32));

        for (Page page : Page.values()) {
            JButton button = sidebarButton(page.title, page.icon, () -> showPage(page));
            navigation.put(page, button);
            GymUi.addRow(top, button);
            top.add(Box.createVerticalStrut(4));
        }
        sidebar.add(top, BorderLayout.NORTH);

        JPanel footer = GymUi.column();
        JSeparator separator = new JSeparator();
        separator.setForeground(new Color(57, 67, 56));
        GymUi.fixedHeight(separator, 1);
        GymUi.addRow(footer, separator);
        footer.add(Box.createVerticalStrut(10));
        GymUi.addRow(footer, undo);
        GymUi.addRow(footer, sidebarButton("Exit", GymUi.Glyph.EXIT,
                () -> dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_CLOSING))));
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private JButton sidebarButton(String text, GymUi.Glyph icon, Runnable action) {
        JButton button = GymUi.button(text, icon, GymUi.ButtonStyle.NAVIGATION, action);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        GymUi.fixedHeight(button, 43);
        return button;
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(GymUi.BACKGROUND);
        header.setBorder(GymUi.padding(18, 26, 15, 26));
        header.add(pageTitle, BorderLayout.WEST);

        JPanel right = GymUi.clear(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH));
        right.add(GymUi.label(date, 13, false, GymUi.MUTED));
        right.add(GymUi.button("Register member", GymUi.Glyph.PLUS, GymUi.ButtonStyle.PRIMARY, this::registerMember));
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private void showPage(Page page) {
        pageTitle.setText(page.title);
        pageLayout.show(pages, page.name());
        navigation.forEach((item, button) -> {
            button.setSelected(item == page);
            button.setForeground(item == page ? GymUi.LIME : GymUi.SIDEBAR_TEXT);
        });
    }

    private JPanel dashboard() {
        JPanel page = new PageContent();
        GymUi.addRow(page, new Hero(() -> showPage(Page.MEMBERSHIPS)));
        page.add(Box.createVerticalStrut(14));

        JPanel metrics = GymUi.clear(new GridLayout(1, 3, 14, 0));
        metrics.add(metric("Total members", totalMembers, GymUi.Glyph.MEMBERS));
        metrics.add(metric("Active memberships", activeMembers, GymUi.Glyph.CARD));
        metrics.add(metric("Without a plan", unassignedMembers, GymUi.Glyph.REPORT));
        GymUi.fixedHeight(metrics, 91);
        GymUi.addRow(page, metrics);
        page.add(Box.createVerticalStrut(14));

        JPanel bottom = GymUi.clear(new GridBagLayout());
        GridBagConstraints columns = new GridBagConstraints();
        columns.fill = GridBagConstraints.BOTH;
        columns.weighty = 1;
        columns.weightx = 0.66;
        columns.insets = new Insets(0, 0, 0, 14);
        JPanel recentCard = tableSection("Recent members", recent,
                GymUi.button("View all", GymUi.Glyph.ARROW, GymUi.ButtonStyle.SECONDARY, () -> showPage(Page.MEMBERS)));
        bottom.add(recentCard, columns);
        columns.gridx = 1;
        columns.weightx = 0.34;
        columns.insets = new Insets(0, 0, 0, 0);
        bottom.add(planBreakdown(), columns);
        GymUi.fixedHeight(bottom, 231);
        GymUi.addRow(page, bottom);
        return page;
    }

    private JPanel metric(String title, JLabel value, GymUi.Glyph icon) {
        GymUi.Card card = new GymUi.Card(new BorderLayout(10, 0));
        card.setBorder(GymUi.padding(13, 15, 12, 15));
        JPanel text = GymUi.column();
        GymUi.addRow(text, GymUi.label(title, 13, true, GymUi.MUTED));
        text.add(Box.createVerticalStrut(2));
        GymUi.addRow(text, value);
        card.add(text, BorderLayout.CENTER);
        JPanel right = GymUi.clear(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        GymUi.Card chip = new GymUi.Card(new GridBagLayout(), GymUi.LIME_SOFT, null, 12);
        chip.setPreferredSize(new Dimension(34, 34));
        chip.add(GymUi.icon(icon, 18, GymUi.FOREST));
        right.add(chip);
        card.add(right, BorderLayout.EAST);
        return card;
    }

    private PlanBreakdown planBreakdown() {
        PlanBreakdown breakdown = new PlanBreakdown();
        breakdowns.add(breakdown);
        return breakdown;
    }

    private JPanel membersPage() {
        JPanel page = new PageContent();
        JTextField search = GymUi.field(17);
        JLabel searchLabel = GymUi.label("Search", 13, true, GymUi.MUTED);
        searchLabel.setIcon(GymUi.Glyph.SEARCH.at(15));
        searchLabel.setLabelFor(search);
        search.setToolTipText("Search by name or member ID");
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { update(); }
            @Override public void removeUpdate(DocumentEvent event) { update(); }
            @Override public void changedUpdate(DocumentEvent event) { update(); }

            private void update() {
                directory.search(search.getText().trim());
            }
        });
        JPanel tools = GymUi.clear(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        tools.add(searchLabel);
        tools.add(search);
        tools.add(GymUi.button("Assign membership", GymUi.Glyph.CARD, GymUi.ButtonStyle.SECONDARY,
                () -> assignMembership(directory.selectedMember(), 1)));
        JPanel section = tableSection("Member directory", directory, tools);
        GymUi.fixedHeight(section, 480);
        GymUi.addRow(page, section);
        return page;
    }

    private JPanel membershipsPage() {
        JPanel page = new PageContent();
        JPanel plans = GymUi.clear(new GridLayout(1, 2, 14, 0));
        plans.add(planCard(MONTHLY, 1, GymUi.SURFACE));
        plans.add(planCard(VIP, 2, new Color(242, 248, 225)));
        GymUi.fixedHeight(plans, 217);
        GymUi.addRow(page, plans);
        page.add(Box.createVerticalStrut(14));

        GymUi.Card extras = new GymUi.Card(new BorderLayout(0, 10));
        extras.setBorder(GymUi.padding(17, 18, 18, 18));
        extras.add(GymUi.label("Optional add-ons", 19, true, GymUi.INK), BorderLayout.NORTH);
        JPanel rows = GymUi.clear(new GridLayout(2, 1, 0, 6));
        rows.add(addOn("Personal trainer", new PersonalTrainerDecorator(MONTHLY), GymUi.Glyph.GYM));
        rows.add(addOn("Locker access", new LockerDecorator(MONTHLY), GymUi.Glyph.LOCK));
        extras.add(rows, BorderLayout.CENTER);
        GymUi.fixedHeight(extras, 139);
        GymUi.addRow(page, extras);
        return page;
    }

    private JPanel planCard(Membership membership, int choice, Color background) {
        GymUi.Card card = new GymUi.Card(new BorderLayout(), background, GymUi.LINE, 18);
        card.setBorder(GymUi.padding(17, 20, 19, 20));
        JPanel top = GymUi.column();
        GymUi.addRow(top, GymUi.icon(GymUi.Glyph.CARD, 22, GymUi.FOREST));
        top.add(Box.createVerticalStrut(7));
        GymUi.addRow(top, GymUi.label(membership.getPlanName(), 21, true, GymUi.INK));
        GymUi.addRow(top, GymUi.label(money(membership.getPrice()), 34, true, GymUi.INK));
        GymUi.addRow(top, GymUi.label(membership.getDurationInDays() + " days", 13, false, GymUi.MUTED));
        card.add(top, BorderLayout.NORTH);
        JPanel bottom = GymUi.clear(new FlowLayout(FlowLayout.LEFT, 0, 0));
        bottom.add(GymUi.button("Assign " + membership.getPlanName(), GymUi.Glyph.ARROW, GymUi.ButtonStyle.SECONDARY,
                () -> assignMembership(null, choice)));
        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    private JPanel addOn(String name, Membership decorator, GymUi.Glyph icon) {
        JPanel row = GymUi.clear(new BorderLayout(9, 0));
        row.add(GymUi.icon(icon, 18, GymUi.FOREST), BorderLayout.WEST);
        row.add(GymUi.label(name, 14, true, GymUi.INK), BorderLayout.CENTER);
        row.add(GymUi.label("+" + money(decorator.getPrice() - MONTHLY.getPrice()), 14, true, GymUi.INK), BorderLayout.EAST);
        return row;
    }

    private JPanel reportsPage() {
        JPanel page = new PageContent();
        PlanBreakdown breakdown = planBreakdown();
        GymUi.fixedHeight(breakdown, 210);
        GymUi.addRow(page, breakdown);
        page.add(Box.createVerticalStrut(14));

        JLabel filterLabel = GymUi.label("Group", 13, true, GymUi.MUTED);
        filterLabel.setLabelFor(reportFilter);
        reportFilter.addActionListener(event -> refreshReport());
        JPanel filter = GymUi.clear(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filter.add(filterLabel);
        filter.add(reportFilter);
        JPanel reportSection = tableSection("Members by plan", report, filter);
        GymUi.fixedHeight(reportSection, 321);
        GymUi.addRow(page, reportSection);
        return page;
    }

    private JPanel tableSection(String title, MemberTable table, JComponent actions) {
        GymUi.Card card = new GymUi.Card(new BorderLayout(0, 10));
        card.setBorder(GymUi.padding(12, 15, 13, 15));
        JPanel heading = GymUi.clear(new BorderLayout(10, 0));
        heading.add(GymUi.label(title, 19, true, GymUi.INK), BorderLayout.CENTER);
        heading.add(actions, BorderLayout.EAST);
        card.add(heading, BorderLayout.NORTH);
        card.add(table, BorderLayout.CENTER);
        return card;
    }

    private void refreshData() {
        List<Member> members = new ArrayList<>(database.getMembers());
        Collections.reverse(members);
        long active = members.stream().filter(member -> member.getActiveMembership() != null).count();
        totalMembers.setText(Integer.toString(members.size()));
        activeMembers.setText(Long.toString(active));
        unassignedMembers.setText(Long.toString(members.size() - active));
        recent.setMembers(members.subList(0, Math.min(members.size(), 5)));
        directory.setMembers(members);
        refreshReport();
        breakdowns.forEach(breakdown -> breakdown.update(members));
        undo.setEnabled(invoker.canUndo());
    }

    private void refreshReport() {
        List<Member> filtered = new ArrayList<>();
        String group = (String) reportFilter.getSelectedItem();
        for (Member member : database.getMembers()) {
            if (groupFor(member).equals(group)) {
                filtered.add(member);
            }
        }
        report.setMembers(filtered);
    }

    private static String groupFor(Member member) {
        Membership plan = member.getActiveMembership();
        if (plan == null) {
            return NO_PLAN;
        }
        String name = plan.getPlanName();
        for (String group : PLAN_GROUPS) {
            if (name.equals(group) || name.startsWith(group + " + ")) {
                return group;
            }
        }
        return name;
    }

    private void registerMember() {
        FormDialog form = new FormDialog("Register member", "Register member");
        JTextField idField = GymUi.field(23);
        JTextField nameField = GymUi.field(23);
        JTextField ageField = GymUi.field(23);
        form.addField("Member ID", idField);
        form.addField("Full name", nameField);
        form.addField("Age", ageField);
        form.open(() -> {
            Member member;
            try {
                member = registration(idField.getText(), nameField.getText(), ageField.getText(), database.getMembers());
            } catch (IllegalArgumentException exception) {
                form.error(exception.getMessage());
                return;
            }
            invoker.executeCommand(new RegisterMemberCommand(member, database));
            undo.setEnabled(invoker.canUndo());
            form.dispose();
        });
    }

    static Member registration(String idText, String nameText, String ageText, List<Member> members) {
        String id = idText.trim();
        String name = nameText.trim();
        if (id.isEmpty() || name.isEmpty()) {
            throw new IllegalArgumentException("Enter a member ID and full name.");
        }
        if (members.stream().anyMatch(member -> member.getId().equals(id))) {
            throw new IllegalArgumentException("This member ID is already registered.");
        }
        int age;
        try {
            age = Integer.parseInt(ageText.trim());
            if (age < 1) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Enter a positive whole number for age.", exception);
        }
        return new Member.Builder(id, name).setAge(age).build();
    }

    private void assignMembership(Member selected, int initialPlan) {
        if (database.getMembers().isEmpty()) {
            notifyUser("Register a member before assigning a membership.");
            registerMember();
            return;
        }
        FormDialog form = new FormDialog("Assign membership", "Activate membership");
        JComboBox<Member> members = new JComboBox<>(database.getMembers().toArray(new Member[0]));
        members.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                         boolean selected, boolean focus) {
                Member member = (Member) value;
                String label = member == null ? "" : member.getName() + "  •  " + member.getId();
                putClientProperty("html.disable", true);
                return super.getListCellRendererComponent(list, label, index, selected, focus);
            }
        });
        if (selected != null) {
            members.setSelectedItem(selected);
        }
        form.addField("Member", members);

        JComboBox<String> plans = new JComboBox<>(new String[]{
                planOption(MONTHLY), planOption(VIP)
        });
        plans.setSelectedIndex(initialPlan - 1);
        form.addField("Plan", plans);
        double trainerFee = new PersonalTrainerDecorator(MONTHLY).getPrice() - MONTHLY.getPrice();
        double lockerFee = new LockerDecorator(MONTHLY).getPrice() - MONTHLY.getPrice();
        JCheckBox trainer = new JCheckBox("Personal trainer (+" + money(trainerFee) + ")");
        JCheckBox locker = new JCheckBox("Locker access (+" + money(lockerFee) + ")");
        trainer.setOpaque(false);
        locker.setOpaque(false);
        GymUi.addRow(form.fields, trainer);
        GymUi.addRow(form.fields, locker);
        form.fields.add(Box.createVerticalStrut(10));

        GymUi.Card total = new GymUi.Card(new BorderLayout(), GymUi.LIME_SOFT, null, 12);
        total.setBorder(GymUi.padding(10, 12, 10, 12));
        total.add(GymUi.label("Total", 14, true, GymUi.INK), BorderLayout.WEST);
        JLabel amount = GymUi.label("", 19, true, GymUi.FOREST);
        total.add(amount, BorderLayout.EAST);
        GymUi.fixedHeight(total, 45);
        GymUi.addRow(form.fields, total);

        Runnable updateTotal = () -> amount.setText(money(selectedMembership(plans, trainer, locker).getPrice()));
        plans.addActionListener(event -> updateTotal.run());
        trainer.addActionListener(event -> updateTotal.run());
        locker.addActionListener(event -> updateTotal.run());
        updateTotal.run();
        form.open(() -> {
            Member member = (Member) members.getSelectedItem();
            Membership membership = selectedMembership(plans, trainer, locker);
            member.setActiveMembership(membership);
            refreshData();
            notifyUser("Activated " + membership.getPlanName() + " for " + member.getName() + ".");
            form.dispose();
        });
    }

    private Membership selectedMembership(JComboBox<String> plans, JCheckBox trainer, JCheckBox locker) {
        Membership membership = MembershipFactory.getMembership(plans.getSelectedIndex() + 1);
        if (trainer.isSelected()) {
            membership = new PersonalTrainerDecorator(membership);
        }
        if (locker.isSelected()) {
            membership = new LockerDecorator(membership);
        }
        return membership;
    }

    private static String planOption(Membership membership) {
        return membership.getPlanName() + "  •  " + money(membership.getPrice())
                + "  •  " + membership.getDurationInDays() + " days";
    }

    private void undoRegistration() {
        invoker.undoLastCommand();
        refreshData();
        notifyUser("Last registration undone.");
    }

    private void notifyUser(String message) {
        status.setText(message);
        status.setVisible(true);
    }

    private static String money(double value) {
        return String.format(Locale.US, "$%.2f", value);
    }

    private static JScrollPane scroll(Component content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(GymUi.BACKGROUND);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private static final class PageContent extends JPanel implements Scrollable {
        PageContent() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBackground(GymUi.BACKGROUND);
            setBorder(GymUi.padding(0, 26, 16, 26));
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) { return visible.height - 16; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private static final class Hero extends JPanel {
        private final Image image;

        Hero(Runnable managePlans) {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(GymUi.padding(23, 24, 19, 24));
            GymUi.fixedHeight(this, 174);
            URL source = GymManagementGUI.class.getResource("/gym-hero.png");
            image = source == null ? null : new ImageIcon(source).getImage();

            JPanel header = GymUi.column();
            GymUi.addRow(header, GymUi.label("Manage memberships", 33, true, Color.WHITE));
            header.add(Box.createVerticalStrut(4));
            GymUi.addRow(header, GymUi.label("Activate plans and add trainer or locker access.", 14, false,
                    new Color(218, 222, 213)));
            add(header, BorderLayout.NORTH);
            JPanel actions = GymUi.clear(new FlowLayout(FlowLayout.LEFT, 0, 0));
            actions.add(GymUi.button("Manage plans", GymUi.Glyph.ARROW, GymUi.ButtonStyle.PRIMARY, managePlans));
            add(actions, BorderLayout.SOUTH);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            int width = getWidth();
            int height = getHeight();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.clip(new RoundRectangle2D.Float(0, 0, width, height, 19, 19));
            g.setColor(GymUi.SIDEBAR);
            g.fillRect(0, 0, width, height);
            if (image != null && image.getWidth(this) > 0) {
                double scale = Math.max((double) width / image.getWidth(this), (double) height / image.getHeight(this));
                int imageWidth = (int) Math.ceil(image.getWidth(this) * scale);
                int imageHeight = (int) Math.ceil(image.getHeight(this) * scale);
                g.drawImage(image, width - imageWidth, (height - imageHeight) / 2, imageWidth, imageHeight, this);
            }
            if (width > 0) {
                g.setPaint(new GradientPaint(0, 0, new Color(11, 16, 11, 230), width * 0.68f, 0,
                        new Color(11, 16, 11, 0)));
                g.fillRect(0, 0, width, height);
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class PlanBreakdown extends GymUi.Card {
        private final JLabel[] counts = new JLabel[PLAN_GROUPS.length];
        private final JProgressBar[] bars = new JProgressBar[PLAN_GROUPS.length];

        PlanBreakdown() {
            super(new BorderLayout(0, 13));
            setBorder(GymUi.padding(14, 16, 16, 16));
            add(GymUi.label("Plan breakdown", 19, true, GymUi.INK), BorderLayout.NORTH);
            JPanel rows = GymUi.clear(new GridLayout(PLAN_GROUPS.length, 1, 0, 10));
            for (int index = 0; index < PLAN_GROUPS.length; index++) {
                String name = PLAN_GROUPS[index];
                JPanel row = GymUi.clear(new BorderLayout(0, 5));
                JPanel label = GymUi.clear(new BorderLayout(10, 0));
                label.add(GymUi.label(name, 13, true, GymUi.MUTED), BorderLayout.WEST);
                counts[index] = GymUi.label("0", 13, true, GymUi.INK);
                label.add(counts[index], BorderLayout.EAST);
                bars[index] = new JProgressBar();
                bars[index].setBackground(GymUi.BACKGROUND);
                bars[index].setForeground(PLAN_COLORS[index]);
                bars[index].setBorderPainted(false);
                bars[index].setPreferredSize(new Dimension(100, 6));
                bars[index].getAccessibleContext().setAccessibleName(name);
                row.add(label, BorderLayout.NORTH);
                JPanel track = GymUi.clear(new BorderLayout());
                track.add(bars[index], BorderLayout.NORTH);
                row.add(track, BorderLayout.CENTER);
                rows.add(row);
            }
            add(rows, BorderLayout.CENTER);
        }

        void update(List<Member> members) {
            for (int index = 0; index < PLAN_GROUPS.length; index++) {
                String group = PLAN_GROUPS[index];
                int count = (int) members.stream().filter(member -> groupFor(member).equals(group)).count();
                counts[index].setText(Integer.toString(count));
                bars[index].setMaximum(Math.max(1, members.size()));
                bars[index].setValue(count);
            }
        }
    }

    private static final class MemberTable extends JPanel {
        private final CardLayout layout = new CardLayout();
        private final MemberModel model;
        private final JTable table;
        private final TableRowSorter<MemberModel> sorter;
        private final JLabel emptyMessage;

        MemberTable(boolean compact, String emptyText) {
            setOpaque(false);
            setLayout(layout);
            model = new MemberModel(compact);
            table = new JTable(model);
            sorter = new TableRowSorter<>(model);
            table.setRowSorter(sorter);
            table.setRowHeight(compact ? 35 : 43);
            table.setFont(GymUi.font(13, false));
            table.setForeground(GymUi.INK);
            table.setBackground(GymUi.SURFACE);
            table.setSelectionBackground(GymUi.LIME_SOFT);
            table.setSelectionForeground(GymUi.INK);
            table.setGridColor(GymUi.LINE);
            table.setShowVerticalLines(false);
            table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            table.getTableHeader().setReorderingAllowed(false);
            table.getTableHeader().setPreferredSize(new Dimension(0, 33));
            table.getTableHeader().setDefaultRenderer(new CellStyle(true));
            table.setDefaultRenderer(Object.class, new CellStyle(false));
            table.setDefaultRenderer(Integer.class, new CellStyle(false));
            int[] widths = compact ? new int[]{130, 74, 175} : new int[]{190, 95, 60, 290, 95};
            for (int index = 0; index < widths.length; index++) {
                table.getColumnModel().getColumn(index).setPreferredWidth(widths[index]);
            }

            JScrollPane listing = scroll(table);
            listing.getViewport().setBackground(GymUi.SURFACE);
            add(listing, "rows");

            GymUi.Card blank = new GymUi.Card(new GridBagLayout(), GymUi.BACKGROUND, null, 12);
            JPanel empty = GymUi.column();
            JLabel icon = GymUi.icon(GymUi.Glyph.MEMBERS, 27, GymUi.FOREST);
            emptyMessage = GymUi.label(emptyText, 14, true, GymUi.MUTED);
            icon.setAlignmentX(Component.CENTER_ALIGNMENT);
            emptyMessage.setAlignmentX(Component.CENTER_ALIGNMENT);
            empty.add(icon);
            empty.add(Box.createVerticalStrut(5));
            empty.add(emptyMessage);
            blank.add(empty);
            add(blank, "empty");
            sorter.addRowSorterListener(event -> showCurrentCard());
            showCurrentCard();
        }

        void setMembers(List<Member> members) {
            model.members = new ArrayList<>(members);
            model.fireTableDataChanged();
            showCurrentCard();
        }

        void search(String query) {
            emptyMessage.setText(query.isEmpty() ? "No members registered yet" : "No members match your search");
            sorter.setRowFilter(query.isEmpty() ? null : RowFilter.regexFilter("(?iu)" + Pattern.quote(query), 0, 1));
            showCurrentCard();
        }

        Member selectedMember() {
            int viewRow = table.getSelectedRow();
            return viewRow < 0 ? null : model.members.get(table.convertRowIndexToModel(viewRow));
        }

        private void showCurrentCard() {
            layout.show(this, table.getRowCount() == 0 ? "empty" : "rows");
        }
    }

    private static final class CellStyle extends DefaultTableCellRenderer {
        private final boolean header;

        CellStyle(boolean header) {
            this.header = header;
            putClientProperty("html.disable", true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            setFont(GymUi.font(header ? 12 : 13, header || column == 0));
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(GymUi.padding(0, 9, 0, 7));
            setBackground(header ? GymUi.BACKGROUND : selected ? GymUi.LIME_SOFT : GymUi.SURFACE);
            setForeground(header ? GymUi.MUTED : "Active".equals(value) ? GymUi.FOREST : GymUi.INK);
            setToolTipText(value == null || header ? null : " " + value);
            if (header && table.getRowSorter() != null) {
                for (RowSorter.SortKey key : table.getRowSorter().getSortKeys()) {
                    if (key.getColumn() == table.convertColumnIndexToModel(column)) {
                        setText(getText() + (key.getSortOrder() == SortOrder.ASCENDING ? "  ↑" : "  ↓"));
                        break;
                    }
                }
            }
            return this;
        }
    }

    private static final class MemberModel extends AbstractTableModel {
        private final String[] columns;
        private final boolean compact;
        private List<Member> members = Collections.emptyList();

        MemberModel(boolean compact) {
            this.compact = compact;
            columns = compact ? new String[]{"Member", "ID", "Membership"}
                    : new String[]{"Member", "ID", "Age", "Membership", "Status"};
        }

        @Override public int getRowCount() { return members.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }
        @Override public Class<?> getColumnClass(int column) { return !compact && column == 2 ? Integer.class : String.class; }

        @Override
        public Object getValueAt(int row, int column) {
            Member member = members.get(row);
            Membership membership = member.getActiveMembership();
            switch (columns[column]) {
                case "Member": return member.getName();
                case "ID": return member.getId();
                case "Age": return member.getAge();
                case "Membership": return membership == null ? NO_PLAN : membership.getPlanName();
                case "Status": return membership == null ? "Unassigned" : "Active";
                default: throw new IllegalArgumentException("Unknown member column");
            }
        }
    }

    private final class FormDialog extends JDialog {
        private final JPanel fields = GymUi.column();
        private final JLabel error = GymUi.label(" ", 13, true, GymUi.DANGER);
        private final String submitText;

        FormDialog(String title, String submitText) {
            super(GymManagementGUI.this, title, ModalityType.APPLICATION_MODAL);
            this.submitText = submitText;
            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
            setResizable(false);
            JPanel content = new JPanel(new BorderLayout(0, 12));
            content.setBackground(GymUi.SURFACE);
            content.setBorder(GymUi.padding(19, 23, 18, 23));
            content.add(GymUi.label(title, 23, true, GymUi.INK), BorderLayout.NORTH);
            content.add(fields, BorderLayout.CENTER);
            setContentPane(content);
            getRootPane().registerKeyboardAction(event -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                    JComponent.WHEN_IN_FOCUSED_WINDOW);
        }

        void addField(String text, JComponent input) {
            JLabel label = GymUi.label(text, 13, true, GymUi.INK);
            label.setLabelFor(input);
            GymUi.addRow(fields, label);
            fields.add(Box.createVerticalStrut(4));
            GymUi.fixedHeight(input, 37);
            GymUi.addRow(fields, input);
            fields.add(Box.createVerticalStrut(9));
        }

        void error(String message) {
            error.setText(message);
        }

        void open(Runnable submit) {
            JPanel footer = GymUi.clear(new BorderLayout(0, 9));
            footer.add(error, BorderLayout.NORTH);
            JPanel actions = GymUi.clear(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            JButton save = GymUi.button(submitText, null, GymUi.ButtonStyle.PRIMARY, submit);
            actions.add(GymUi.button("Cancel", null, GymUi.ButtonStyle.SECONDARY, this::dispose));
            actions.add(save);
            footer.add(actions, BorderLayout.EAST);
            getContentPane().add(footer, BorderLayout.SOUTH);
            getRootPane().setDefaultButton(save);
            pack();
            setSize(Math.max(420, getWidth()), getHeight());
            setLocationRelativeTo(GymManagementGUI.this);
            setVisible(true);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            GymUi.configureDefaults();
            new GymManagementGUI().setVisible(true);
        });
    }
}
