package ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * Custom creamy, light-themed modal dialogs that match the in-game UI/UX.
 */
public final class ThemedDialog {
    public static final Color INK = new Color(0x2B193D);
    public static final Color CREAM = new Color(0xF6E9C7);
    public static final Color CREAM_LIGHT = new Color(0xFFF8E7);
    public static final Color YELLOW = new Color(0xF2DEA5);
    public static final Color PINK = new Color(0xFFB2C2);
    public static final Color HOVER_CREAM = new Color(0xEFE0BA);

    private static final Font TITLE_FONT = new Font("Georgia", Font.BOLD, 19);
    private static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 15);
    private static final Font BUTTON_FONT = new Font("SansSerif", Font.BOLD, 14);

    private ThemedDialog() {}

    public static int showOptionDialog(Component parent, String message, String title,
            String[] options, String defaultOption) {
        final int[] result = { -1 };
        JDialog dialog = createBaseDialog(parent, title, () -> result[0] = -1);

        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(16, 22, 18, 22));
        content.add(createMessageArea(message), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        JButton defaultBtn = null;
        for (int i = 0; i < options.length; i++) {
            final int index = i;
            boolean isDefault = options[i].equals(defaultOption);
            JButton btn = createPillButton(options[i], isDefault);
            btn.addActionListener(e -> {
                result[0] = index;
                dialog.dispose();
            });
            buttons.add(btn);
            if (isDefault) defaultBtn = btn;
        }
        content.add(buttons, BorderLayout.SOUTH);

        finishDialog(dialog, content, defaultBtn, parent);
        return result[0];
    }

    public static boolean showConfirmDialog(Component parent, String message, String title) {
        return showOptionDialog(parent, message, title, new String[] { "Yes", "No" }, "Yes") == 0;
    }

    public static void showMessageDialog(Component parent, String message, String title) {
        showOptionDialog(parent, message, title, new String[] { "OK" }, "OK");
    }

    public static String showInputDialog(Component parent, String message, String title,
            String[] choices, String defaultChoice) {
        final String[] result = { null };
        JDialog dialog = createBaseDialog(parent, title, () -> result[0] = null);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(16, 22, 18, 22));

        JLabel label = new JLabel(message);
        label.setFont(BODY_FONT);
        label.setForeground(INK);
        content.add(label, BorderLayout.NORTH);

        JComboBox<String> combo = new JComboBox<>(choices);
        if (defaultChoice != null) combo.setSelectedItem(defaultChoice);
        styleComboBox(combo);
        content.add(combo, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        JButton okBtn = createPillButton("OK", true);
        okBtn.addActionListener(e -> {
            Object sel = combo.getSelectedItem();
            result[0] = sel != null ? sel.toString() : null;
            dialog.dispose();
        });
        JButton cancelBtn = createPillButton("Cancel", false);
        cancelBtn.addActionListener(e -> {
            result[0] = null;
            dialog.dispose();
        });
        buttons.add(okBtn);
        buttons.add(cancelBtn);
        content.add(buttons, BorderLayout.SOUTH);

        finishDialog(dialog, content, okBtn, parent);
        return result[0];
    }

    public static boolean showFormDialog(Component parent, String title, JComponent form) {
        final boolean[] confirmed = { false };
        JDialog dialog = createBaseDialog(parent, title, () -> confirmed[0] = false);

        styleFormComponents(form);

        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(16, 22, 18, 22));
        content.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        JButton okBtn = createPillButton("OK", true);
        okBtn.addActionListener(e -> {
            confirmed[0] = true;
            dialog.dispose();
        });
        JButton cancelBtn = createPillButton("Cancel", false);
        cancelBtn.addActionListener(e -> {
            confirmed[0] = false;
            dialog.dispose();
        });
        buttons.add(okBtn);
        buttons.add(cancelBtn);
        content.add(buttons, BorderLayout.SOUTH);

        finishDialog(dialog, content, okBtn, parent);
        return confirmed[0];
    }

    private static JDialog createBaseDialog(Component parent, String title, Runnable onCancel) {
        Window owner = parent != null ? SwingUtilities.getWindowAncestor(parent) : null;
        JDialog dialog = new JDialog(owner, title, JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));

        JPanel root = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                g2.setColor(CREAM);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 22, 22);
                g2.setColor(INK);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 22, 22);
                g2.dispose();
            }
        };
        root.setOpaque(false);

        JPanel header = createHeader(dialog, title, onCancel);
        root.add(header, BorderLayout.NORTH);
        dialog.setContentPane(root);

        dialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "closeDialog");
        dialog.getRootPane().getActionMap().put("closeDialog", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                onCancel.run();
                dialog.dispose();
            }
        });

        return dialog;
    }

    private static JPanel createHeader(JDialog dialog, String title, Runnable onCancel) {
        JPanel header = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                g2.setColor(YELLOW);
                g2.fillRoundRect(2, 2, w - 4, h + 10, 20, 20);
                g2.setColor(INK);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawLine(2, h - 1, w - 3, h - 1);
                g2.dispose();
            }
        };
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 12));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(TITLE_FONT);
        titleLabel.setForeground(INK);
        header.add(titleLabel, BorderLayout.WEST);

        JButton closeBtn = new JButton("×") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isRollover()) {
                    g2.setColor(PINK);
                    g2.fillOval(2, 2, getWidth() - 4, getHeight() - 4);
                }
                g2.setColor(INK);
                g2.setFont(new Font("SansSerif", Font.BOLD, 18));
                java.awt.FontMetrics fm = g2.getFontMetrics();
                String text = "×";
                int x = (getWidth() - fm.stringWidth(text)) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(text, x, y);
                g2.dispose();
            }
        };
        closeBtn.setPreferredSize(new Dimension(28, 28));
        closeBtn.setBorderPainted(false);
        closeBtn.setContentAreaFilled(false);
        closeBtn.setFocusPainted(false);
        closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> {
            onCancel.run();
            dialog.dispose();
        });
        header.add(closeBtn, BorderLayout.EAST);

        // Allow dragging the undecorated dialog by its header
        final Point[] dragOffset = { null };
        MouseAdapter drag = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragOffset[0] = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragOffset[0] != null) {
                    Point loc = dialog.getLocation();
                    dialog.setLocation(loc.x + e.getX() - dragOffset[0].x,
                            loc.y + e.getY() - dragOffset[0].y);
                }
            }
        };
        header.addMouseListener(drag);
        header.addMouseMotionListener(drag);

        return header;
    }

    private static JTextArea createMessageArea(String message) {
        JTextArea area = new JTextArea(message);
        area.setFont(BODY_FONT);
        area.setForeground(INK);
        area.setOpaque(false);
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(null);
        // Set a comfortable width so multi-line text wraps nicely
        area.setSize(new Dimension(440, Short.MAX_VALUE));
        Dimension pref = area.getPreferredSize();
        area.setPreferredSize(new Dimension(Math.max(320, Math.min(480, pref.width + 8)), pref.height));
        return area;
    }

    private static JButton createPillButton(String text, boolean primary) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                Color fill;
                if (getModel().isPressed()) {
                    fill = PINK;
                } else if (getModel().isRollover()) {
                    fill = primary ? PINK : HOVER_CREAM;
                } else {
                    fill = primary ? YELLOW : CREAM_LIGHT;
                }
                g2.setColor(fill);
                g2.fillRoundRect(1, 1, w - 2, h - 2, 18, 18);
                g2.setColor(INK);
                g2.setStroke(new BasicStroke(1.6f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 18, 18);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(BUTTON_FONT);
        btn.setForeground(INK);
        btn.setBorder(BorderFactory.createEmptyBorder(7, 16, 7, 16));
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private static void styleComboBox(JComboBox<String> combo) {
        combo.setFont(BODY_FONT);
        combo.setForeground(INK);
        combo.setBackground(CREAM_LIGHT);
        combo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(INK, 1, true),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        combo.setPreferredSize(new Dimension(340, 36));
    }

    private static void styleFormComponents(JComponent form) {
        form.setOpaque(false);
        for (Component c : form.getComponents()) {
            if (c instanceof JLabel lbl) {
                lbl.setFont(BODY_FONT);
                lbl.setForeground(INK);
            } else if (c instanceof JTextField tf) {
                tf.setFont(BODY_FONT);
                tf.setForeground(INK);
                tf.setBackground(CREAM_LIGHT);
                tf.setCaretColor(INK);
                tf.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(INK, 1, true),
                        BorderFactory.createEmptyBorder(4, 8, 4, 8)));
            }
        }
    }

    private static void finishDialog(JDialog dialog, JPanel content, JButton defaultBtn, Component parent) {
        dialog.getContentPane().add(content, BorderLayout.CENTER);
        if (defaultBtn != null) {
            dialog.getRootPane().setDefaultButton(defaultBtn);
        }
        dialog.pack();
        dialog.setShape(new RoundRectangle2D.Double(0, 0, dialog.getWidth(), dialog.getHeight(), 22, 22));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }
}
