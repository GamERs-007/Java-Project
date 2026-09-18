package com.bombcat.ui;

import com.bombcat.engine.*;
import com.bombcat.engine.Action;
import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.util.EnumSet;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/** A time-based stage for detached game events. Painting never advances game rules. */
final class TableBoard extends JPanel {
    private static final int WIDTH = 840, HEIGHT = 660;
    private VisibleGameState view, before;
    private GameController.VisualEvent event;
    private boolean canAct, thinking, reduced;
    private long eventStart, turnStart, hoverStart;
    private Action hovered, previousHover;
    private final Consumer<Action> onAction;
    private final LongSupplier clock;
    private final SoundHooks sound;
    private final EnumSet<SoundHooks.Cue> sounded = EnumSet.noneOf(SoundHooks.Cue.class);
    private final Motion.Particles particles = new Motion.Particles(), celebration = new Motion.Particles();

    TableBoard(Consumer<Action> onAction) { this(onAction, System::nanoTime, SoundHooks.SILENT); }
    TableBoard(Consumer<Action> onAction, LongSupplier clock, SoundHooks sound) {
        this.onAction = onAction; this.clock = clock; this.sound = sound;
        setOpaque(false); setPreferredSize(new Dimension(WIDTH, HEIGHT));
        getAccessibleContext().setAccessibleName("BombCat card table");
        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                Action next = actionAt(e.getPoint());
                if (next != hovered) {
                    previousHover = hovered; hovered = next; hoverStart = clock.getAsLong();
                    if (next != null) sound.emit(SoundHooks.Cue.HOVER);
                }
                setCursor(Cursor.getPredefinedCursor(next == null ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
                setToolTipText(next == Action.DRAW ? "Draw a card" : next == Action.USE_SKIP ? "Skip your draw" : next == Action.USE_PREDICT ? "Peek at the next card. It is still your turn." : null);
                repaint();
            }
            @Override public void mouseExited(MouseEvent e) { previousHover = hovered; hovered = null; hoverStart = clock.getAsLong(); repaint(); }
            @Override public void mouseClicked(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                Action action = actionAt(e.getPoint());
                if (action != null) { sound.emit(SoundHooks.Cue.CLICK); onAction.accept(action); }
            }
        };
        addMouseListener(mouse); addMouseMotionListener(mouse);
    }
    void reset(VisibleGameState initial) {
        view = initial; before = null; event = null; hovered = previousHover = null;
        particles.clear(); celebration.clear(); sounded.clear(); turnStart = clock.getAsLong();
        canAct = false; thinking = false; refreshAccessibility(); repaint();
    }
    void setReducedMotion(boolean reduced) { this.reduced = reduced; repaint(); }
    void controls(boolean canAct, boolean thinking) {
        this.canAct = canAct; this.thinking = thinking;
        if (!canAct) hovered = previousHover = null;
        refreshAccessibility(); repaint();
    }
    int play(VisibleGameState after, GameController.VisualEvent raw) {
        before = view; view = after;
        // Defensive redaction even if a caller accidentally supplies an opponent's normal draw.
        event = new GameController.VisualEvent(raw.actor(), raw.action(),
                raw.actor() == after.player() || raw.card() == CardType.BOMBCAT ? raw.card() : null, raw.kitUsed());
        canAct = false; thinking = false; eventStart = clock.getAsLong(); hovered = previousHover = null;
        particles.clear(); celebration.clear(); sounded.clear();
        boolean bomb = event.card() == CardType.BOMBCAT;
        if (bomb) {
            particles.burst(470, 266, .48, 18, UiStyle.GOLD, Motion.Shape.SPARK);
            if (event.kitUsed()) {
                particles.burst(465, 291, 1.03, 25, UiStyle.MINT, Motion.Shape.STAR);
                particles.burst(465, 291, 1.03, 14, UiStyle.BLUE, Motion.Shape.SPARK);
            } else {
                particles.burst(465, 291, .96, 30, UiStyle.CORAL, Motion.Shape.DEBRIS);
                particles.burst(465, 291, .99, 18, new Color(116, 106, 126), Motion.Shape.SMOKE);
            }
        } else if (event.action() == Action.USE_PREDICT) particles.burst(470, 285, .3, 22, UiStyle.LILAC, Motion.Shape.STAR);
        else if (event.action() == Action.USE_SKIP) particles.burst(380, 300, .06, 15, UiStyle.GOLD, Motion.Shape.STREAK);
        else particles.burst(468, event.actor() == view.player() ? 515 : 105, .4, 10, UiStyle.MINT, Motion.Shape.SPARK);
        if (view.winner().isPresent()) {
            boolean win = view.winner().orElseThrow() == view.player();
            celebration.burst(420, 240, 0, 35, win ? UiStyle.GOLD : UiStyle.MUTED, win ? Motion.Shape.CONFETTI : Motion.Shape.SMOKE);
            if (win) celebration.burst(420, 220, .12, 22, UiStyle.MINT, Motion.Shape.STAR);
        }
        tick(); repaint(); return duration();
    }
    void finish() {
        before = null; turnStart = clock.getAsLong(); tick(); refreshAccessibility(); repaint();
    }
    private int duration() { return event == null ? 0 : Motion.duration(event, reduced); }
    private double age() { return (clock.getAsLong() - eventStart) / 1_000_000_000.0; }
    private boolean active() { return event != null && before != null && age() < duration() / 1000.0; }
    private VisibleGameState shown() { return active() ? before : view; }
    private boolean resultVisible() { return view != null && view.status() != GameStatus.IN_PROGRESS && !active(); }
    private void cue(SoundHooks.Cue cue) { if (sounded.add(cue)) sound.emit(cue); }
    void tick() {
        if (event == null) return;
        cue(event.action() == Action.DRAW ? SoundHooks.Cue.DRAW : event.action() == Action.USE_SKIP ? SoundHooks.Cue.SKIP : SoundHooks.Cue.PREDICT);
        double a = reduced ? age() * (event.card() == CardType.BOMBCAT ? 2.7 : 1) : age();
        if (event.card() == CardType.BOMBCAT && a >= .5) cue(SoundHooks.Cue.BOMB_REVEAL);
        if (event.card() == CardType.BOMBCAT && a >= 1.0) cue(event.kitUsed() ? SoundHooks.Cue.KIT : SoundHooks.Cue.EXPLOSION);
        if (resultVisible() && view.winner().isPresent()) cue(view.winner().orElseThrow() == view.player() ? SoundHooks.Cue.WIN : SoundHooks.Cue.LOSS);
    }
    private void refreshAccessibility() { getAccessibleContext().setAccessibleDescription(snapshotText()); }
    String snapshotText() {
        if (view == null) return "";
        var v = shown();
        return "Current turn: " + (v.currentPlayer() == v.player() ? "You" : "AI Cat")
                + "\nAI Cat cards: " + v.opponentHandSize() + "\nCards remaining: " + v.remainingCards()
                + "\nKit: " + count(v, CardType.KIT) + " Skip: " + count(v, CardType.SKIP) + " Predict: " + count(v, CardType.PREDICT)
                + "\nYour prediction: " + v.predictedCard().map(Enum::name).orElse("None")
                + (resultVisible() ? "\nGame over. " + resultText() : "");
    }
    private long count(VisibleGameState v, CardType card) { return v.ownHand().stream().filter(c -> c == card).count(); }
    private double scale() { return Math.min(getWidth() / (double) WIDTH, getHeight() / (double) HEIGHT); }
    private Action actionAt(Point point) {
        if (!canAct || view == null || active() || resultVisible()) return null;
        double s = scale(); if (s <= 0) return null;
        Point2D p = new Point2D.Double((point.x - (getWidth() - WIDTH * s) / 2) / s, (point.y - (getHeight() - HEIGHT * s) / 2) / s);
        Action action = new Rectangle(278, 207, 125, 180).contains(p) ? Action.DRAW
                : new Rectangle(396, 432, 123, 182).contains(p) ? Action.USE_SKIP
                : new Rectangle(543, 432, 129, 182).contains(p) ? Action.USE_PREDICT : null;
        return action != null && view.legalActions().contains(action) ? action : null;
    }
    private double hover(Action action) {
        if (reduced) return hovered == action ? 1 : 0;
        double p = Motion.out((clock.getAsLong() - hoverStart) / 140_000_000.0);
        return hovered == action ? p : previousHover == action ? 1 - p : 0;
    }
    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics); if (view == null) return;
        Graphics2D g = (Graphics2D) graphics.create(); double s = scale();
        g.translate((getWidth() - WIDTH * s) / 2, (getHeight() - HEIGHT * s) / 2); g.scale(s, s);
        if (!reduced && event != null && event.card() == CardType.BOMBCAT) {
            double start = event.kitUsed() ? 1.02 : .96;
            g.translate(Motion.shake(age(), start, .4, event.kitUsed() ? 4 : 10, 0), Motion.shake(age(), start, .4, 5, 1.2));
        }
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        paintTable(g); paintPlayers(g); paintDeck(g); paintHand(g);
        if (active()) paintAction(g);
        if (!reduced) particles.paint(g, age());
        if (resultVisible()) paintGameOver(g);
        g.dispose();
    }
    private void text(Graphics2D g, String text, int x, int y, int size, Color color) {
        g.setFont(UiStyle.font(size, true)); g.setColor(color); CardView.centered(g, text, x, y);
    }
    private void paintTable(Graphics2D g) {
        PixelArt.box(g, 12, 40, 816, 594, UiStyle.SHADOW, UiStyle.SHADOW);
        PixelArt.box(g, 20, 34, 800, 588, new Color(85, 61, 81), UiStyle.LINE);
        PixelArt.box(g, 32, 45, 776, 563, UiStyle.FELT, UiStyle.FELT_LIGHT);
        g.setColor(new Color(42, 94, 95));
        for (int y = 65; y < 596; y += 20) for (int x = 48; x < 793; x += 20) g.fillRect(x, y, 2, 2);
        g.setColor(new Color(54, 111, 106)); g.setStroke(new BasicStroke(2)); g.drawRoundRect(48, 164, 744, 250, 90, 90);
        PixelArt.paw(g, 77, 272, 10, new Color(46, 105, 102));
        boolean yours = shown().currentPlayer() == view.player();
        Color color = yours ? UiStyle.GOLD : UiStyle.LILAC;
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 50));
        g.fillRect(38, yours ? 603 : 48, 764, 4);
        int slide = reduced ? 0 : (int) (-9 * (1 - Motion.out((clock.getAsLong() - turnStart) / 230_000_000.0)));
        PixelArt.box(g, 268, 16 + slide, 304, 36, UiStyle.SHADOW, color);
        text(g, resultVisible() ? "ROUND COMPLETE" : yours ? "YOUR TURN" : "AI CAT'S TURN", 420, 40 + slide, 16, color);
        text(g, "MIDNIGHT CARD CLUB", 420, 650, 11, UiStyle.MUTED);
    }
    private PixelArt.Mood mood(PlayerId player) {
        if (resultVisible()) return view.winner().map(w -> w == player ? PixelArt.Mood.CELEBRATING : PixelArt.Mood.DEFEATED).orElse(PixelArt.Mood.RELIEVED);
        if (event != null && event.actor() == player && age() < duration() / 1000.0 + .4) {
            if (event.card() == CardType.BOMBCAT) {
                if (!reduced && age() < .48) return PixelArt.Mood.WORRIED;
                return (reduced ? age() > .38 : age() > 1.05)
                        ? event.kitUsed() ? PixelArt.Mood.RELIEVED : PixelArt.Mood.DEFEATED : PixelArt.Mood.SHOCKED;
            }
            if (event.action() == Action.USE_PREDICT) return PixelArt.Mood.THINKING;
            if (event.action() == Action.USE_SKIP) return PixelArt.Mood.HAPPY;
            return PixelArt.Mood.RELIEVED;
        }
        if (thinking && player == PlayerId.SECOND) return PixelArt.Mood.THINKING;
        if (event != null && event.action() == Action.USE_SKIP && event.actor() != player && age() < .8) return PixelArt.Mood.ANGRY;
        return risk() >= .3 ? PixelArt.Mood.WORRIED : PixelArt.Mood.CALM;
    }
    private void paintPlayers(Graphics2D g) {
        boolean blink = !reduced && clock.getAsLong() / 150_000_000L % 33 == 0;
        boolean yours = shown().currentPlayer() == view.player();
        if (!resultVisible()) PixelArt.box(g, 51, yours ? 471 : 62, 133, 101, UiStyle.FELT, yours ? UiStyle.GOLD : UiStyle.LILAC);
        int bob = !reduced && resultVisible() ? (int) (Math.abs(Math.sin(age() * 7)) * -5) : 0;
        PixelArt.cat(g, 61, 65 + (view.winner().orElse(null) == PlayerId.SECOND ? bob : 0), 4, UiStyle.LILAC, mood(PlayerId.SECOND), blink);
        text(g, "AI CAT", 277, 82, 17, UiStyle.INK);
        text(g, shown().opponentHandSize() + (shown().opponentHandSize() == 1 ? " card" : " cards"), 277, 105, 12, UiStyle.LILAC);
        int shownCards = Math.min(8, shown().opponentHandSize());
        for (int i = 0; i < shownCards; i++) {
            Graphics2D card = (Graphics2D) g.create();
            card.rotate((i - (shownCards - 1) / 2.0) * .035, 448 + i * 30, 135);
            CardView.back(card, 423 + i * 30, 68 + (int) (Math.abs(i - (shownCards - 1) / 2.0) * 2), 47, 67); card.dispose();
        }
        if (shown().opponentHandSize() > 8) text(g, "+" + (shown().opponentHandSize() - 8), 730, 104, 12, UiStyle.INK);
        PixelArt.cat(g, 61, 474 + (view.winner().orElse(null) == PlayerId.FIRST ? bob : 0), 4, UiStyle.GOLD, mood(PlayerId.FIRST), blink);
        text(g, "YOU", 117, 597, 15, UiStyle.INK);
        if (thinking && !active() && !resultVisible()) {
            String dots = reduced ? "..." : ".".repeat(1 + (int) (clock.getAsLong() / 230_000_000L % 3));
            text(g, "Hmm" + dots, 275, 143, 12, UiStyle.GOLD);
        } else if (event != null && event.actor() == PlayerId.SECOND && age() < duration() / 1000.0 + .45)
            text(g, event.card() == CardType.BOMBCAT ? event.kitUsed() && age() > 1.03 ? "Phew!" : "Mrrrow?!" : event.action() == Action.USE_SKIP ? "Your problem!" : event.action() == Action.USE_PREDICT ? "I see..." : "Safe. For now.", 278, 143, 12, UiStyle.GOLD);
    }
    private double risk() { return shown().remainingCards() == 0 ? 0 : (double) shown().remainingBombCats() / shown().remainingCards(); }
    private void paintDeck(Graphics2D g) {
        text(g, "DRAW PILE", 342, 201, 12, UiStyle.INK);
        double lift = hover(Action.DRAW); Graphics2D deck = (Graphics2D) g.create();
        deck.translate(342, 300 - 7 * lift); deck.scale(1 + .035 * lift, 1 + .035 * lift); deck.translate(-342, -300);
        if (lift > .01) PixelArt.box(deck, 278, 212, 126, 179, UiStyle.GOLD, UiStyle.GOLD);
        for (int i = 2; i >= 0; i--) CardView.back(deck, 285 + i * 4, 220 + i * 4, 110, 158);
        deck.dispose();
        PixelArt.box(g, 313, 354, 58, 33, UiStyle.GOLD, UiStyle.SHADOW);
        text(g, Integer.toString(shown().remainingCards()), 342, 377, 18, UiStyle.SHADOW);
        CardType peek = shown().predictedCard().orElse(null);
        text(g, peek != null ? "YOUR PEEK" : "ON THE TABLE", 506, 201, 12, UiStyle.INK);
        if (peek != null && !active()) CardView.paint(g, peek, 453, 221, 105, 151, true);
        else {
            PixelArt.box(g, 453, 221, 105, 151, new Color(33, 74, 80), UiStyle.FELT_LIGHT);
            PixelArt.paw(g, 478, 278, 7, UiStyle.FELT_LIGHT);
            text(g, "TAKE A CHANCE", 506, 351, 10, UiStyle.MINT);
        }
        text(g, "DANGER", 696, 247, 12, UiStyle.MUTED);
        int bars = risk() == 0 ? 0 : risk() < .2 ? 1 : risk() < .35 ? 2 : risk() < .5 ? 3 : 4;
        for (int i = 0; i < 4; i++) {
            g.setColor(i < bars ? bars >= 3 ? UiStyle.CORAL : UiStyle.GOLD : UiStyle.FELT_LIGHT);
            g.fillRect(639 + i * 30, 302 - i * 9, 22, 15 + i * 9);
        }
        text(g, bars >= 3 ? "WHISKERS UP!" : bars == 0 ? "ALL CLEAR" : "STAY SHARP", 696, 342, 11, bars >= 3 ? UiStyle.CORAL : UiStyle.GOLD);
    }
    private void paintHand(Graphics2D g) {
        text(g, "YOUR HAND", 449, 433, 12, UiStyle.GOLD);
        CardType[] types = {CardType.KIT, CardType.SKIP, CardType.PREDICT};
        for (int i = 0; i < types.length; i++) {
            CardType type = types[i]; int x = 252 + i * 148;
            long count = count(shown(), type);
            Action action = type == CardType.SKIP ? Action.USE_SKIP : type == CardType.PREDICT ? Action.USE_PREDICT : null;
            double lift = action == null ? 0 : hover(action);
            Graphics2D card = (Graphics2D) g.create();
            card.translate(x + 55, 608 - lift * 13); card.rotate((i - 1) * .035 * (1 - lift));
            card.scale(1 + .045 * lift, 1 + .045 * lift); card.translate(-x - 55, -608);
            if (lift > .01) PixelArt.box(card, x - 5, 446, 120, 168, PixelArt.color(type), PixelArt.color(type));
            for (int j = Math.min(2, (int) count - 1); j > 0; j--) CardView.paint(card, type, x + j * 5, 451 - j * 4, 110, 158, true);
            CardView.paint(card, type, x, 451, 110, 158, count > 0);
            PixelArt.box(card, x + 79, 442, 40, 28, count > 0 ? UiStyle.INK : UiStyle.PANEL, UiStyle.SHADOW);
            text(card, "x" + count, x + 99, 463, 15, count > 0 ? UiStyle.SHADOW : UiStyle.MUTED);
            card.dispose();
        }
        text(g, "Kit saves you automatically. Click Skip or Predict to play it.", 459, 629, 11, UiStyle.INK);
    }
    private void flyingCard(Graphics2D g, CardType card, double x, double y, double size, double rotation, double flip) {
        CardMotion.paint(g,card,x,y,size,rotation,flip);
    }
    private void paintAction(Graphics2D g) {
        if (reduced) {
            CardType face = event.card() != null ? event.card() : event.action() == Action.USE_SKIP ? CardType.SKIP : event.action() == Action.USE_PREDICT ? CardType.PREDICT : null;
            flyingCard(g, face, 503, 293, 1, 0, 1);
            banner(g, actionMessage(), event.card() == CardType.BOMBCAT ? UiStyle.CORAL : UiStyle.GOLD); return;
        }
        if (event.card() == CardType.BOMBCAT) { paintBomb(g); return; }
        double a = age(); boolean own = event.actor() == view.player();
        if (event.action() == Action.DRAW) {
            double p = Motion.smooth(a / .22), leave = Motion.smooth((a - .32) / .22);
            double x = Motion.mix(342, 472, p), y = Motion.mix(296, 275, p);
            double targetX = own ? event.card() == CardType.KIT ? 307 : event.card() == CardType.SKIP ? 455 : 603 : 550;
            x = Motion.mix(x, targetX, leave); y = Motion.mix(y, own ? 525 : 102, leave);
            double flip = own ? a < .15 ? -1 : Motion.mix(-1, 1, Motion.clamp((a - .15) / .12)) : -1;
            flyingCard(g, event.card(), x, y, Motion.mix(1.15, own ? .78 : .43, leave), (1 - p) * -.12, flip);
        } else if (event.action() == Action.USE_SKIP) {
            double p = Motion.out(a / .28);
            flyingCard(g, CardType.SKIP, Motion.mix(own ? 455 : 540, 900, p), Motion.mix(own ? 525 : 100, 275, p), .9, p * .3, 1);
            banner(g, "SKIPPED!", UiStyle.GOLD);
        } else {
            double dim = Math.sin(Motion.clamp(a / .95) * Math.PI) * .48;
            g.setColor(new Color(15, 17, 32, (int) (255 * dim))); g.fillRect(32, 48, 776, 563);
            double p = Motion.out(a / .25);
            CardType peek = own ? view.predictedCard().orElse(null) : null;
            if (a < .3) flyingCard(g, CardType.PREDICT, Motion.mix(own ? 603 : 550, 474, p), Motion.mix(own ? 530 : 102, 289, p), 1, 0, 1);
            else {
                glow(g, 474, 289, UiStyle.LILAC, 1.1);
                double settle = Motion.smooth((a - .78) / .17);
                double flip = Motion.mix(-1, 1, Motion.clamp((a - .3) / .2));
                flyingCard(g, peek, Motion.mix(474, 506, settle), 292, Motion.mix(1.18, .95, settle), 0, own ? flip : -1);
            }
            banner(g, own ? a < .46 ? "PEEK AHEAD..." : "FOR YOUR EYES ONLY" : "AI CAT TAKES A PEEK...", UiStyle.LILAC);
        }
    }
    private void glow(Graphics2D g, int x, int y, Color color, double size) {
        for (int i = 4; i >= 1; i--) {
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 12 + i * 3));
            int w = (int) (120 * size + i * 13), h = (int) (165 * size + i * 13);
            g.fillRoundRect(x - w / 2, y - h / 2, w, h, 25, 25);
        }
    }
    private void paintBomb(Graphics2D g) {
        double a = age(); boolean kit = event.kitUsed();
        double p = Motion.out(a / .22);
        if (a < .98) {
            double flip = a < .4 ? -1 : Motion.mix(-1, 1, Motion.clamp((a - .4) / .2));
            double size = a < .4 ? 1 : 1 + .24 * Motion.out((a - .4) / .2);
            if (a >= .4) {
                glow(g, 470, 285, UiStyle.CORAL, size);
                // One restrained warning pulse rather than rapid full-screen flashing.
                g.setColor(new Color(255, 117, 124, (int) (35 * Math.sin(Motion.clamp((a - .4) / .58) * Math.PI))));
                g.fillRect(32, 48, 776, 563);
            }
            flyingCard(g, CardType.BOMBCAT, Motion.mix(342, 470, p), Motion.mix(296, 285, p), size, 0, flip);
        }
        if (kit && a >= .78) {
            double fly = Motion.out((a - .78) / .25), vanish = Motion.smooth((a - 1.25) / .28);
            if (a < 1.05) flyingCard(g, CardType.BOMBCAT, 470, 285, 1.2, 0, 1);
            if (a < 1.55) {
                glow(g, 470, 285, UiStyle.MINT, 1.2 - vanish);
                flyingCard(g, CardType.KIT, Motion.mix(event.actor() == view.player() ? 307 : 550, 470, fly),
                        Motion.mix(event.actor() == view.player() ? 520 : 100, 285, fly), 1.1 * (1 - vanish), .14 * (1 - fly), 1);
                if (a >= 1.02) {
                    int r = (int) (73 + Motion.out((a - 1.02) / .35) * 48);
                    g.setColor(UiStyle.MINT); g.setStroke(new BasicStroke(5)); g.drawOval(470 - r, 285 - r, r * 2, r * 2);
                }
            }
        } else if (!kit && a >= .96 && a < 1.32) {
            double blast = Motion.out((a - .96) / .36);
            Graphics2D flash = (Graphics2D) g.create(); flash.setComposite(AlphaComposite.SrcOver.derive((float) (1 - blast)));
            for (int i = 0; i < 12; i++) {
                double angle = i * Math.PI / 6; int r = (int) (30 + 110 * blast);
                PixelArt.star(flash, 453 + (int) (Math.cos(angle) * r), 266 + (int) (Math.sin(angle) * r), 10, i % 2 == 0 ? UiStyle.GOLD : UiStyle.CORAL);
            }
            flash.dispose();
        }
        banner(g, a < .4 ? "WAIT..." : a < 1.02 ? "BOMBCAT!" : kit ? "DEFUSED!" : "KABOOM!", a >= 1.02 && kit ? UiStyle.MINT : UiStyle.CORAL);
    }
    private String actionMessage() {
        return event.card() == CardType.BOMBCAT ? event.kitUsed() ? "DEFUSED!" : "BOMBCAT!"
                : event.action() == Action.USE_SKIP ? "SKIPPED!" : event.action() == Action.USE_PREDICT ? "PEEK AHEAD..." : "SAFE... FOR NOW.";
    }
    private void banner(Graphics2D g, String message, Color color) {
        PixelArt.box(g, 248, 390, 354, 38, UiStyle.SHADOW, color); text(g, message, 425, 416, 15, color);
    }
    String resultText() {
        return view.winner().map(w -> w == view.player() ? "You win! AI Cat ran out of Kits." : "AI Cat wins. No Kit left to save you.")
                .orElse("A draw! The deck is empty. Both cats survive.");
    }
    private void paintGameOver(Graphics2D g) {
        double t = event == null ? 1 : Math.max(0, age() - duration() / 1000.0);
        double p = reduced ? 1 : Motion.out(t / .38);
        g.setColor(new Color(15, 17, 32, (int) (195 * p))); g.fillRect(20, 48, 800, 578);
        Graphics2D result = (Graphics2D) g.create(); result.setComposite(AlphaComposite.SrcOver.derive((float) p));
        int y = 170 + (int) ((1 - p) * 18);
        boolean won = view.winner().orElse(null) == view.player(), draw = view.winner().isEmpty();
        PixelArt.box(result, 151, y + 7, 538, 311, UiStyle.SHADOW, UiStyle.SHADOW);
        PixelArt.box(result, 144, y, 538, 311, UiStyle.PANEL, won ? UiStyle.GOLD : draw ? UiStyle.LILAC : UiStyle.CORAL);
        if (!reduced) celebration.paint(result, t);
        PixelArt.centeredWord(result, won ? "YOU WIN!" : draw ? "A DRAW!" : "OH NO!", 413, y + 26, 5, won ? UiStyle.GOLD : UiStyle.CORAL);
        int jump = !reduced && won ? (int) (-Math.abs(Math.sin(t * 7)) * 7) : 0;
        PixelArt.cat(result, 259, y + 102 + jump, 5, UiStyle.GOLD, won ? PixelArt.Mood.CELEBRATING : draw ? PixelArt.Mood.RELIEVED : PixelArt.Mood.DEFEATED, false);
        PixelArt.cat(result, 439, y + 102, 5, UiStyle.LILAC, won ? PixelArt.Mood.ANGRY : draw ? PixelArt.Mood.RELIEVED : PixelArt.Mood.CELEBRATING, false);
        text(result, resultText(), 413, y + 239, 12, UiStyle.INK);
        text(result, view.completedTurns() + " TURNS  /  " + (won ? "One lucky cat." : draw ? "Live to play another round." : "Nine lives. One more round?"), 413, y + 268, 12, UiStyle.MUTED);
        result.dispose();
    }
}
