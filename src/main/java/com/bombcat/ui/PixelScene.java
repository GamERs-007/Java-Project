package com.bombcat.ui;

import com.bombcat.engine.CardType;
import javax.swing.*;
import java.awt.*;

/** Arcade room and original title artwork, painted beneath ordinary Swing controls. */
final class PixelScene extends JPanel {
    enum Kind { ROOM, TITLE, LOBBY }
    private final Kind kind;
    private boolean animations = true;
    PixelScene(Kind kind) { this.kind = kind; setOpaque(true); setBackground(UiStyle.BACKGROUND); }
    void setAnimations(boolean enabled) { animations = enabled; repaint(); }
    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setColor(UiStyle.BACKGROUND); g.fillRect(0, 0, getWidth(), getHeight());
        for (int y = 12; y < getHeight(); y += 32) for (int x = 12; x < getWidth(); x += 32) {
            g.setColor(new Color(35, 33, 55)); g.fillRect(x, y, 3, 3);
        }
        g.setColor(new Color(45, 36, 63));
        for (int x = 0; x < getWidth(); x += 72) g.fillRect(x, getHeight() - 50, 68, 50);
        if (kind == Kind.TITLE) paintTitle(g);
        if (kind == Kind.LOBBY) paintLobby(g);
        g.dispose();
    }
    private void paintTitle(Graphics2D source) {
        Graphics2D g = (Graphics2D) source.create();
        double scale = Math.min((getWidth() - 420) / 670.0, getHeight() / 730.0);
        scale = Math.max(0.5, scale); g.translate(15, (getHeight() - 730 * scale) / 2); g.scale(scale, scale);
        int bob = animations ? (int) (Math.sin(System.nanoTime() / 550_000_000.0) * 4) : 0;
        g.setFont(UiStyle.font(13, true)); g.setColor(UiStyle.LILAC); CardView.centered(g, "WELCOME TO THE MIDNIGHT CARD CLUB", 330, 92);
        PixelArt.centeredWord(g, "BOMB", 334, 130, 11, UiStyle.PURPLE);
        PixelArt.centeredWord(g, "BOMB", 330, 123, 11, UiStyle.GOLD);
        PixelArt.centeredWord(g, "CAT", 334, 224, 12, UiStyle.PURPLE);
        PixelArt.centeredWord(g, "CAT", 330, 217, 12, UiStyle.INK);
        boolean glint = animations && System.nanoTime() / 350_000_000L % 9 == 0;
        PixelArt.star(g, 85, 164, 7, glint ? UiStyle.INK : UiStyle.CORAL); PixelArt.star(g, 556, 250, 5, glint ? UiStyle.INK : UiStyle.MINT);
        PixelArt.box(g, 46, 415, 570, 200, new Color(58, 49, 71), UiStyle.SHADOW);
        PixelArt.box(g, 56, 405, 550, 180, UiStyle.FELT, UiStyle.FELT_LIGHT);
        PixelArt.paw(g, 247, 480, 13, new Color(48, 104, 102));
        PixelArt.cat(g, 66, 327 + bob, 6, UiStyle.GOLD, PixelArt.Mood.HAPPY, false);
        PixelArt.cat(g, 433, 327 - bob, 6, UiStyle.LILAC, PixelArt.Mood.THINKING, false);
        Graphics2D left = (Graphics2D) g.create(); left.rotate(-0.18, 270, 479); CardView.paint(left, CardType.SKIP, 209, 400, 105, 151, true); left.dispose();
        Graphics2D right = (Graphics2D) g.create(); right.rotate(0.18, 397, 479); CardView.paint(right, CardType.PREDICT, 330, 400, 105, 151, true); right.dispose();
        CardView.paint(g, CardType.BOMBCAT, 275, 372 + bob, 110, 158, true);
        g.setColor(UiStyle.INK); g.setFont(UiStyle.font(17, true)); CardView.centered(g, "Small paws. Big risks.", 330, 664);
        g.setColor(UiStyle.MUTED); g.setFont(UiStyle.font(12, false)); CardView.centered(g, "DRAW / DODGE / PEEK / SURVIVE", 330, 696);
        g.dispose();
    }
    private void paintLobby(Graphics2D source) {
        Graphics2D g = (Graphics2D) source.create();
        double scale = Math.min(getWidth() / 460.0, getHeight() / 480.0);
        g.translate((getWidth() - 460 * scale) / 2, (getHeight() - 480 * scale) / 2); g.scale(scale, scale);
        PixelArt.centeredWord(g, "CAT CLUB", 230, 30, 5, UiStyle.GOLD);
        PixelArt.box(g, 24, 211, 412, 192, UiStyle.FELT, UiStyle.FELT_LIGHT);
        PixelArt.cat(g, 45, 148, 5, UiStyle.GOLD, PixelArt.Mood.HAPPY, false);
        PixelArt.cat(g, 280, 148, 5, UiStyle.LILAC, PixelArt.Mood.THINKING, false);
        CardView.back(g, 126, 255, 85, 122); CardView.paint(g, CardType.BOMBCAT, 245, 250, 85, 122, true);
        PixelArt.centeredWord(g, "VS", 230, 176, 3, UiStyle.CORAL);
        g.setFont(UiStyle.font(12, false)); g.setColor(UiStyle.MUTED); CardView.centered(g, "Outlast the other cats. Keep your whiskers.", 230, 450);
        g.dispose();
    }
}
