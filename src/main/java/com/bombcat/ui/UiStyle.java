package com.bombcat.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;

final class UiStyle {
    // Stay below a 15.6 ms Windows timer quantum; 16 ms can become a 31 ms wait.
    // Animations use elapsed nanoseconds, not a fixed step per callback.
    static final int FRAME_DELAY_MS = 15;
    static final Color BACKGROUND = new Color(24, 24, 43), SHADOW = new Color(15, 17, 32);
    static final Color PANEL = new Color(39, 39, 64), LINE = new Color(76, 72, 108);
    static final Color INK = new Color(255, 241, 211), MUTED = new Color(164, 161, 187);
    static final Color GOLD = new Color(255, 204, 103), CORAL = new Color(255, 117, 124);
    static final Color MINT = new Color(123, 220, 177), LILAC = new Color(190, 163, 243);
    static final Color BLUE = new Color(109, 192, 227), PURPLE = new Color(85, 62, 123);
    static final Color FELT = new Color(100, 32, 49), FELT_LIGHT = new Color(145, 66, 77);
    static final String FONT_FAMILY = java.util.Arrays.stream(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames())
            .anyMatch(name -> name.equalsIgnoreCase("Consolas")) ? "Consolas" : Font.MONOSPACED;
    private static final Font[][] FONTS = new Font[2][97];
    static {
        for(int style=0;style<2;style++)for(int size=1;size<FONTS[style].length;size++)
            FONTS[style][size]=new Font(FONT_FAMILY,style==1?Font.BOLD:Font.PLAIN,size);
    }
    private UiStyle() {}
    static Font font(int size, boolean bold) {
        return size>0 && size<FONTS[0].length?FONTS[bold?1:0][size]:new Font(FONT_FAMILY,bold?Font.BOLD:Font.PLAIN,size);
    }
    static void installFonts() {
        var defaults = UIManager.getDefaults();
        for (Object key : java.util.Collections.list(defaults.keys())) {
            if (defaults.get(key) instanceof Font old)
                UIManager.put(key, new javax.swing.plaf.FontUIResource(new Font(FONT_FAMILY, old.getStyle(), old.getSize())));
        }
    }
    static void apply(Component component) {
        Font old = component.getFont();
        component.setFont(old == null ? font(13, false) : new Font(FONT_FAMILY, old.getStyle(), old.getSize()));
        component.setForeground(INK);
        if (component instanceof JCheckBox checkbox) checkbox.setOpaque(false);
        if (component instanceof JButton button && !(button instanceof ArcadeButton)) button.setBackground(LINE);
        if (component instanceof JPanel panel) {
            panel.setBackground(BACKGROUND);
            // The game paints its whole surface. Keep it opaque so each animation frame
            // does not also repaint the navigation containers behind it.
            if (!(panel instanceof PixelScene) && !(panel instanceof PartyTable)) panel.setOpaque(false);
        }
        if (component instanceof JTextArea area) { area.setBackground(PANEL); area.setCaretColor(GOLD); }
        if (component instanceof JTextField field) {
            field.setBackground(PANEL); field.setCaretColor(GOLD);
            field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE, 2), new EmptyBorder(9, 10, 9, 10)));
        }
        if (component instanceof JComboBox<?> combo) {
            combo.setUI(new BasicComboBoxUI() {
                @Override public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean focus) {
                    g.setColor(PANEL); g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
                }
                @Override public void paintCurrentValue(Graphics g, Rectangle bounds, boolean focus) {
                    g.setColor(INK); g.setFont(font(14, false));
                    String label = String.valueOf(comboBox.getSelectedItem());
                    while (label.length() > 1 && g.getFontMetrics().stringWidth(label) > bounds.width - 14) label = label.substring(0, label.length() - 1);
                    g.drawString(label, bounds.x + 8, bounds.y + (bounds.height + g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2);
                }
            }); combo.setBackground(PANEL); combo.setForeground(INK);
            combo.setBorder(BorderFactory.createLineBorder(LINE, 2));
            combo.setRenderer(new DefaultListCellRenderer() {
                @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                    var label = super.getListCellRendererComponent(list, value, index, selected, focus);
                    label.setFont(font(14, false));
                    label.setBackground(selected ? PURPLE : PANEL); label.setForeground(INK); setBorder(new EmptyBorder(5, 8, 5, 8));
                    return label;
                }
            });
        }
        if (component instanceof JScrollBar bar) bar.setUI(new BasicScrollBarUI() {
            @Override protected void configureScrollBarColors() { thumbColor = LINE; trackColor = PANEL; }
        });
        if (component instanceof JScrollPane scroll) { scroll.setBorder(BorderFactory.createLineBorder(LINE)); scroll.getViewport().setBackground(PANEL); }
        if (component instanceof JProgressBar bar) { bar.setBackground(PANEL); bar.setForeground(MINT); }
        if (component instanceof JTable table) {
            table.setBackground(PANEL); table.setSelectionBackground(PURPLE); table.setSelectionForeground(INK);
            table.getTableHeader().setBackground(PURPLE); table.getTableHeader().setForeground(INK); table.getTableHeader().setFont(font(12, true));
        }
        if (component instanceof Container container) for (Component child : container.getComponents()) apply(child);
    }
    static JPanel section(String title, JComponent content) {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JLabel label = new JLabel(title); label.setFont(font(12, true));
        panel.add(label, BorderLayout.NORTH); panel.add(content, BorderLayout.CENTER); return panel;
    }
}
