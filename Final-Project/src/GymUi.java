import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

final class GymUi {
    static final Color BACKGROUND = new Color(245, 246, 241);
    static final Color SURFACE = Color.WHITE;
    static final Color INK = new Color(26, 33, 23);
    static final Color MUTED = new Color(86, 97, 87);
    static final Color LINE = new Color(225, 230, 221);
    static final Color LIME = new Color(206, 243, 91);
    static final Color LIME_SOFT = new Color(239, 248, 216);
    static final Color FOREST = new Color(48, 80, 29);
    static final Color SIDEBAR = new Color(24, 29, 24);
    static final Color SIDEBAR_TEXT = new Color(190, 202, 187);
    static final Color DANGER = new Color(156, 45, 38);

    private GymUi() {
    }

    static void configureDefaults() {
        UIManager.put("Label.font", font(13, false));
        UIManager.put("Button.font", font(13, true));
        UIManager.put("TextField.font", font(14, false));
        UIManager.put("ComboBox.font", font(14, false));
        UIManager.put("CheckBox.font", font(14, false));
        UIManager.put("Panel.background", SURFACE);
        UIManager.put("ComboBox.background", SURFACE);
        UIManager.put("ComboBox.foreground", INK);
    }

    static Font font(int size, boolean bold) {
        return new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size);
    }

    static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel label = new JLabel(text);
        label.putClientProperty("html.disable", true);
        label.setFont(font(size, bold));
        label.setForeground(color);
        return label;
    }

    static JPanel clear(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    static JPanel column() {
        JPanel panel = clear(null);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }

    static EmptyBorder padding(int top, int left, int bottom, int right) {
        return new EmptyBorder(top, left, bottom, right);
    }

    static void addRow(JPanel column, JComponent row) {
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        column.add(row);
    }

    static void fixedHeight(JComponent component, int height) {
        component.setPreferredSize(new Dimension(component.getPreferredSize().width, height));
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
    }

    static JTextField field(int columns) {
        JTextField field = new JTextField(columns);
        field.setForeground(INK);
        field.setBackground(SURFACE);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), padding(8, 10, 8, 10)));
        return field;
    }

    static JLabel icon(Glyph glyph, int size, Color color) {
        JLabel icon = new JLabel(glyph.at(size));
        icon.setForeground(color);
        return icon;
    }

    static class Card extends JPanel {
        private final Color fill;
        private final Color outline;
        private final int radius;

        Card(LayoutManager layout) {
            this(layout, SURFACE, LINE, 18);
        }

        Card(LayoutManager layout, Color fill, Color outline, int radius) {
            super(layout);
            this.fill = fill;
            this.outline = outline;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            RoundRectangle2D shape = new RoundRectangle2D.Float(
                    0.5f, 0.5f, getWidth() - 1, getHeight() - 1, radius, radius);
            g.setColor(fill);
            g.fill(shape);
            if (outline != null) {
                g.setColor(outline);
                g.draw(shape);
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    enum ButtonStyle { PRIMARY, SECONDARY, NAVIGATION }

    static JButton button(String text, Glyph glyph, ButtonStyle style, Runnable action) {
        JButton button = new JButton(text, glyph == null ? null : glyph.at(17)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean hover = getModel().isRollover() || getModel().isPressed();
                Color fill = SURFACE;
                Color outline = LINE;
                if (style == ButtonStyle.PRIMARY) {
                    fill = hover ? new Color(185, 222, 72) : LIME;
                    outline = fill;
                } else if (style == ButtonStyle.NAVIGATION) {
                    fill = isSelected() ? new Color(51, 62, 39)
                            : hover && isEnabled() ? new Color(40, 48, 39) : SIDEBAR;
                    outline = fill;
                } else if (hover) {
                    fill = BACKGROUND;
                }
                g.setColor(fill);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g.setColor(hasFocus() ? new Color(110, 147, 58) : outline);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setFont(font(13, true));
        button.setForeground(style == ButtonStyle.NAVIGATION ? SIDEBAR_TEXT : INK);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setBorder(padding(10, 13, 10, 13));
        button.setIconTextGap(9);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(event -> action.run());
        return button;
    }

    enum Glyph {
        GYM, DASHBOARD, MEMBERS, CARD, REPORT, PLUS, UNDO, EXIT, SEARCH, ARROW, CHECK, LOCK;

        Icon at(int size) {
            return new Icon() {
                @Override
                public int getIconWidth() {
                    return size;
                }

                @Override
                public int getIconHeight() {
                    return size;
                }

                @Override
                public void paintIcon(Component c, Graphics graphics, int x, int y) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.translate(x, y);
                    g.scale(size / 24.0, size / 24.0);
                    g.setColor(c.isEnabled() ? c.getForeground() : new Color(115, 124, 115));
                    g.setStroke(new BasicStroke(1.75f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    switch (Glyph.this) {
                        case GYM:
                            g.drawLine(2, 12, 22, 12);
                            g.drawRoundRect(4, 6, 4, 12, 2, 2);
                            g.drawRoundRect(16, 6, 4, 12, 2, 2);
                            break;
                        case DASHBOARD:
                            g.drawRoundRect(3, 3, 7, 7, 2, 2);
                            g.drawRoundRect(14, 3, 7, 7, 2, 2);
                            g.drawRoundRect(3, 14, 7, 7, 2, 2);
                            g.drawRoundRect(14, 14, 7, 7, 2, 2);
                            break;
                        case MEMBERS:
                            g.drawOval(6, 3, 7, 7);
                            g.drawArc(3, 13, 13, 12, 0, 180);
                            g.drawArc(12, 4, 6, 6, 270, 180);
                            g.drawArc(13, 13, 8, 11, 0, 85);
                            break;
                        case CARD:
                            g.drawRoundRect(3, 5, 18, 14, 4, 4);
                            g.drawLine(3, 10, 21, 10);
                            g.drawLine(7, 15, 10, 15);
                            break;
                        case REPORT:
                            g.drawLine(4, 4, 4, 20);
                            g.drawLine(4, 20, 21, 20);
                            g.drawLine(9, 16, 9, 12);
                            g.drawLine(14, 16, 14, 8);
                            g.drawLine(19, 16, 19, 5);
                            break;
                        case PLUS:
                            g.drawLine(5, 12, 19, 12);
                            g.drawLine(12, 5, 12, 19);
                            break;
                        case UNDO:
                            g.drawPolyline(new int[]{8, 3, 8}, new int[]{4, 9, 14}, 3);
                            g.drawLine(3, 9, 14, 9);
                            g.drawArc(9, 9, 11, 11, 270, 180);
                            break;
                        case EXIT:
                            g.drawPolyline(new int[]{11, 4, 4, 11}, new int[]{4, 4, 20, 20}, 4);
                            g.drawLine(9, 12, 21, 12);
                            g.drawPolyline(new int[]{16, 21, 16}, new int[]{7, 12, 17}, 3);
                            break;
                        case SEARCH:
                            g.drawOval(4, 4, 11, 11);
                            g.drawLine(14, 14, 20, 20);
                            break;
                        case ARROW:
                            g.drawLine(4, 12, 20, 12);
                            g.drawPolyline(new int[]{14, 20, 14}, new int[]{6, 12, 18}, 3);
                            break;
                        case CHECK:
                            g.drawPolyline(new int[]{5, 10, 19}, new int[]{12, 17, 7}, 3);
                            break;
                        case LOCK:
                            g.drawRoundRect(5, 11, 14, 10, 3, 3);
                            g.drawArc(8, 4, 8, 10, 0, 180);
                            g.drawLine(8, 9, 8, 11);
                            g.drawLine(16, 9, 16, 11);
                            break;
                    }
                    g.dispose();
                }
            };
        }
    }
}
