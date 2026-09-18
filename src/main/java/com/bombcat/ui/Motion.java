package com.bombcat.ui;

import com.bombcat.engine.Action;
import com.bombcat.engine.CardType;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Time-based drawing helpers; no engine references or game randomness. */
final class Motion {
    private Motion() {}
    static double clamp(double p) { return Math.max(0, Math.min(1, p)); }
    static double out(double p) { return 1 - Math.pow(1 - clamp(p), 3); }
    static double smooth(double p) { p = clamp(p); return p * p * (3 - 2 * p); }
    static double mix(double a, double b, double p) { return a + (b - a) * p; }
    static int duration(GameController.VisualEvent event, boolean reduced) {
        if (reduced) return event.card() == CardType.BOMBCAT ? 650 : event.action() == Action.USE_PREDICT ? 400 : 140;
        return event.card() == CardType.BOMBCAT ? (event.kitUsed() ? 1600 : 1750)
                : event.action() == Action.USE_SKIP ? 280 : event.action() == Action.USE_PREDICT ? 950 : 540;
    }
    static double shake(double age, double start, double duration, double strength, double phase) {
        double p = (age - start) / duration;
        return p < 0 || p > 1 ? 0 : Math.sin(p * 61 + phase) * Math.pow(1 - p, 2) * strength;
    }
    enum Shape { SPARK, SMOKE, DEBRIS, STAR, STREAK, CONFETTI }
    private record Particle(double x, double y, double vx, double vy, double start,
                            double life, double size, Color color, Shape shape) {}
    static final class Particles {
        private final List<Particle> particles = new ArrayList<>();
        void clear() { particles.clear(); }
        int size() { return particles.size(); }
        void burst(int x, int y, double start, int count, Color color, Shape shape) {
            // Stable variation keeps repainting pure and screenshot timelines repeatable.
            for (int i = 0; i < count && particles.size() < 100; i++) {
                double angle = i * 2.399963, speed = shape == Shape.SMOKE ? 32 + i % 4 * 9 : 65 + i % 7 * 19;
                particles.add(new Particle(x, y, Math.cos(angle) * speed, Math.sin(angle) * speed - 30,
                        start + i % 3 * .012, shape == Shape.CONFETTI ? 2.5 : .65 + i % 5 * .1,
                        shape == Shape.SMOKE ? 13 + i % 6 : 3 + i % 4, color, shape));
            }
        }
        void paint(Graphics2D source, double age) {
            Graphics2D g = (Graphics2D) source.create();
            for (Particle p : particles) {
                double t = age - p.start; if (t < 0 || t > p.life) continue;
                double progress = t / p.life;
                g.setComposite(AlphaComposite.SrcOver.derive((float) ((1 - progress) * (p.shape == Shape.SMOKE ? .6 : 1))));
                int x = (int) (p.x + p.vx * t), y = (int) (p.y + p.vy * t + (p.shape == Shape.SMOKE ? -25 : 90) * t * t);
                int s = (int) (p.size * (p.shape == Shape.SMOKE ? 1 + progress * 2 : 1));
                g.setColor(p.color);
                switch (p.shape) {
                    case STAR, SPARK -> PixelArt.star(g, x, y, Math.max(1, s / 2), p.color);
                    case STREAK -> g.fillRect(x, y, s * 6, 2);
                    case CONFETTI -> g.fillRect(x, y, s, Math.max(2, (int) (s * Math.abs(Math.cos(t * 8)))));
                    default -> PixelArt.box(g, x, y, s + 4, s + 4, p.color, p.color);
                }
            }
            g.dispose();
        }
    }
}
