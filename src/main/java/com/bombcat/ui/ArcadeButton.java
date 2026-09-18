package com.bombcat.ui;

import javax.swing.*;
import java.awt.*;

/** Native button focus and keyboard semantics with a short, reversible hover tween. */
final class ArcadeButton extends JButton {
    private Color accent = UiStyle.LILAC;
    private boolean reduced, target;
    private double hover, from;
    private long start;
    private final Timer tween = new Timer(UiStyle.FRAME_DELAY_MS, e -> animate());
    ArcadeButton(String text, Runnable action) { this(text, action, SoundHooks.SILENT); }
    ArcadeButton(String text, Runnable action, SoundHooks sound) {
        super(text); addActionListener(e -> { sound.emit(SoundHooks.Cue.CLICK); action.run(); });
        setFont(UiStyle.font(14, true)); setBorder(BorderFactory.createEmptyBorder(12, 17, 15, 17));
        setContentAreaFilled(false); setOpaque(false); setFocusPainted(false); setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        getModel().addChangeListener(e -> {
            boolean next = isEnabled() && getModel().isRollover();
            if (next != target) {
                target = next; from = hover; start = System.nanoTime();
                if (next) sound.emit(SoundHooks.Cue.HOVER);
                if (reduced) { hover = next ? 1 : 0; repaint(); } else tween.start();
            }
        });
    }
    void setReducedMotion(boolean reduced) { this.reduced = reduced; tween.stop(); hover = target ? 1 : 0; repaint(); }
    private void animate() {
        double p = Motion.out((System.nanoTime() - start) / 130_000_000.0);
        hover = Motion.mix(from, target ? 1 : 0, p); if (p >= 1) tween.stop(); repaint();
    }
    @Override public void removeNotify() { tween.stop(); super.removeNotify(); }
    ArcadeButton accent(Color accent) { this.accent = accent; return this; }
    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        int offset = getModel().isPressed() && isEnabled() ? 4 : (int) (-3 * hover);
        PixelArt.box(g, 1, 5, getWidth() - 2, getHeight() - 5, UiStyle.SHADOW, UiStyle.SHADOW);
        Color fill = !isEnabled() ? UiStyle.PANEL : new Color((int) Motion.mix(accent.getRed(), 255, hover * .25),
                (int) Motion.mix(accent.getGreen(), 255, hover * .25), (int) Motion.mix(accent.getBlue(), 255, hover * .25));
        PixelArt.box(g, 1, Math.max(0, offset + 3), getWidth() - 2, getHeight() - 9, fill, !isEnabled() ? UiStyle.LINE : UiStyle.SHADOW);
        g.setFont(getFont()); g.setColor(isEnabled() ? UiStyle.SHADOW : UiStyle.MUTED);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2 - 2 + offset);
        if (hasFocus()) { g.setColor(UiStyle.INK); g.drawRect(6, 6, getWidth() - 13, getHeight() - 17); }
        g.dispose();
    }
}
