package com.bombcat.ui;

import com.bombcat.engine.CardType;
import java.awt.*;


/** Original geometric sprites with Consolas lettering; no image downloads. */
final class PixelArt {
    enum Mood { CALM, THINKING, HAPPY, WORRIED, SHOCKED, ANGRY, RELIEVED, DEFEATED, CELEBRATING }
    private PixelArt() {}
    /** Keep the original title anchors, but render every letter through the shared font. */
    static void centeredWord(Graphics2D source, String text, int center, int y, int scale, Color color) {
        Graphics2D g = (Graphics2D) source.create();
        g.setFont(UiStyle.font(scale * 11, true));
        g.setColor(color);
        String label = text.toUpperCase(java.util.Locale.ROOT);
        var glyphs = g.getFont().createGlyphVector(g.getFontRenderContext(), label);
        var bounds = glyphs.getVisualBounds();
        g.drawGlyphVector(glyphs, (float) (center - bounds.getCenterX()), (float) (y - bounds.getY()));
        g.dispose();
    }
    static void box(Graphics2D g, int x, int y, int w, int h, Color fill, Color edge) {
        g.setColor(edge); g.fillRect(x + 4, y, w - 8, h); g.fillRect(x, y + 4, w, h - 8);
        g.setColor(fill); g.fillRect(x + 4, y + 4, w - 8, h - 8);
    }
    static void star(Graphics2D g, int x, int y, int s, Color color) {
        g.setColor(color); g.fillRect(x + s, y, s, 3 * s); g.fillRect(x, y + s, 3 * s, s);
    }
    static void paw(Graphics2D g, int x, int y, int p, Color color) {
        g.setColor(color); g.fillRect(x + 2*p, y + 3*p, 4*p, 3*p);
        g.fillRect(x, y + p, 2*p, 2*p); g.fillRect(x + 2*p, y, p, 2*p);
        g.fillRect(x + 4*p, y, p, 2*p); g.fillRect(x + 6*p, y + p, 2*p, 2*p);
    }
    static void cat(Graphics2D source, int x, int y, int scale, Color fur, Mood mood, boolean blink) {
        SeatedCat.paint(source,x,y,28.0*scale,26.0*scale,
                fur.equals(UiStyle.GOLD)?com.bombcat.engine.CatLook.Fur.ORANGE:com.bombcat.engine.CatLook.Fur.WHITE,
                null,mood,blink);
    }
    static Color color(CardType type) {
        return switch (type) { case BOMBCAT -> UiStyle.CORAL; case KIT -> UiStyle.MINT; case SKIP -> UiStyle.GOLD; case PREDICT -> UiStyle.LILAC; };
    }
    static void icon(Graphics2D source, CardType type, int x, int y, int p) {
        DetailedCardArt.paint(source,type,x,y,PartyArt.ICON_SIZE*p);
    }
}
