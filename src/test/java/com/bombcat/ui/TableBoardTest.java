package com.bombcat.ui;

import com.bombcat.engine.*;
import com.bombcat.engine.Action;
import org.junit.jupiter.api.Test;
import javax.swing.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.jupiter.api.Assertions.*;

class TableBoardTest {
    static GameStateView state(PlayerId current, List<CardType> hand, Optional<CardType> peek, GameStatus status, Optional<PlayerId> winner) {
        return new GameStateView(PlayerId.FIRST, current, hand, 5, 18, 4, peek,
                status == GameStatus.IN_PROGRESS && current == PlayerId.FIRST ? Set.of(Action.DRAW, Action.USE_SKIP, Action.USE_PREDICT) : Set.of(), status, winner, 9);
    }
    static GameStateView ready() {
        return state(PlayerId.FIRST, List.of(CardType.KIT, CardType.SKIP, CardType.SKIP, CardType.PREDICT), Optional.empty(), GameStatus.IN_PROGRESS, Optional.empty());
    }
    @Test void clicksRespectLegalActionsLocksAndResizing() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var actions = new ArrayList<Action>(); var table = new TableBoard(actions::add);
            var engine = new GameEngine(new Random(2)); table.reset(engine.getView(PlayerId.FIRST)); table.controls(true, false);
            table.setSize(840, 660); click(table, 340, 290); click(table, 450, 500); click(table, 600, 500);
            assertEquals(List.of(Action.DRAW), actions);
            table.setSize(1000, 660); click(table, 420, 290); assertEquals(2, actions.size());
            table.controls(false, true); click(table, 420, 290); assertEquals(2, actions.size());
        });
    }
    @Test void privateOpponentDrawsHaveIdenticalFramesAndCues() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var clock = new AtomicLong(1_000_000_000L); var cues = new ArrayList<SoundHooks.Cue>();
            var table = new TableBoard(a -> fail(), clock::get, cues::add);
            var first = state(PlayerId.SECOND, ready().ownHand(), Optional.empty(), GameStatus.IN_PROGRESS, Optional.empty());
            List<int[]> baseline = new ArrayList<>();
            for (CardType card : List.of(CardType.KIT, CardType.SKIP, CardType.PREDICT)) {
                clock.set(1_000_000_000L); table.reset(first); table.play(ready(), new GameController.VisualEvent(PlayerId.SECOND, Action.DRAW, card, false));
                for (int i = 0; i < 6; i++) {
                    var pixels = pixels(render(table));
                    if (card == CardType.KIT) baseline.add(pixels); else assertArrayEquals(baseline.get(i), pixels);
                    clock.addAndGet(100_000_000L); table.tick();
                }
            }
            assertEquals(List.of(SoundHooks.Cue.DRAW, SoundHooks.Cue.DRAW, SoundHooks.Cue.DRAW), cues);
        });
    }
    @Test void bombSequenceDefersOutcomeAndEmitsEachCueOnce() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var clock = new AtomicLong(1_000_000_000L); var cues = new ArrayList<SoundHooks.Cue>();
            var table = new TableBoard(a -> fail(), clock::get, cues::add); var initial = ready();
            var ended = state(PlayerId.FIRST, List.of(CardType.BOMBCAT), Optional.empty(), GameStatus.WON, Optional.of(PlayerId.SECOND));
            table.reset(initial); int duration = table.play(ended, new GameController.VisualEvent(PlayerId.FIRST, Action.DRAW, CardType.BOMBCAT, false));
            assertFalse(table.snapshotText().contains("Game over"));
            clock.addAndGet(500_000_000L); table.tick(); render(table); table.tick();
            assertEquals(List.of(SoundHooks.Cue.DRAW, SoundHooks.Cue.BOMB_REVEAL), cues);
            clock.addAndGet(600_000_000L); table.tick(); assertTrue(cues.contains(SoundHooks.Cue.EXPLOSION));
            assertFalse(cues.contains(SoundHooks.Cue.LOSS)); assertFalse(table.snapshotText().contains("Game over"));
            clock.set(1_000_000_000L + duration * 1_000_000L); table.finish(); table.tick();
            assertTrue(table.snapshotText().contains("Game over")); assertEquals(1, Collections.frequency(cues, SoundHooks.Cue.LOSS));
            assertEquals(ready(), initial);
        });
    }
    @Test void reducedMotionAndMissingAudioStaySafe() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var clock = new AtomicLong(1_000_000_000L);
            var table = new TableBoard(a -> fail(), clock::get, c -> { throw new IllegalStateException("missing asset"); });
            table.reset(ready()); table.setReducedMotion(true);
            table.play(ready(), new GameController.VisualEvent(PlayerId.FIRST, Action.DRAW, CardType.BOMBCAT, true));
            var a = pixels(render(table)); clock.addAndGet(100_000_000L); table.tick();
            assertArrayEquals(a, pixels(render(table)), "No moving effects in reduced motion");
            var particles = new Motion.Particles(); particles.burst(0, 0, 0, 1000, UiStyle.GOLD, Motion.Shape.STAR);
            assertTrue(particles.size() <= 100);
        });
    }
    @Test void kitCancelsExplosionAndPredictKeepsItsPaidReveal() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var clock = new AtomicLong(1_000_000_000L); var cues = new ArrayList<SoundHooks.Cue>();
            var table = new TableBoard(a -> fail(), clock::get, cues::add);
            table.reset(ready()); table.play(ready(), new GameController.VisualEvent(PlayerId.FIRST, Action.DRAW, CardType.BOMBCAT, true));
            clock.addAndGet(1_100_000_000L); table.tick(); table.tick();
            assertEquals(1, Collections.frequency(cues, SoundHooks.Cue.KIT));
            assertFalse(cues.contains(SoundHooks.Cue.EXPLOSION));
            table.finish();
            var paid = state(PlayerId.FIRST, ready().ownHand(), Optional.of(CardType.BOMBCAT), GameStatus.IN_PROGRESS, Optional.empty());
            table.play(paid, new GameController.VisualEvent(PlayerId.FIRST, Action.USE_PREDICT, null, false));
            clock.addAndGet(1_000_000_000L); table.finish();
            assertTrue(table.snapshotText().contains("Your prediction: BOMBCAT"));
            assertTrue(table.snapshotText().contains("Current turn: You"));
        });
    }
    @Test void renderEverySequenceToPreviewWithoutMutatingObservations() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                Files.createDirectories(Path.of("target/game-feel-preview"));
                var clock = new AtomicLong(1_000_000_000L); var table = new TableBoard(a -> fail(), clock::get, SoundHooks.SILENT);
                var events = List.of(new GameController.VisualEvent(PlayerId.FIRST, Action.DRAW, CardType.SKIP, false),
                        new GameController.VisualEvent(PlayerId.SECOND, Action.DRAW, null, false),
                        new GameController.VisualEvent(PlayerId.FIRST, Action.USE_SKIP, null, false),
                        new GameController.VisualEvent(PlayerId.FIRST, Action.USE_PREDICT, null, false),
                        new GameController.VisualEvent(PlayerId.FIRST, Action.DRAW, CardType.BOMBCAT, true),
                        new GameController.VisualEvent(PlayerId.FIRST, Action.DRAW, CardType.BOMBCAT, false),
                        new GameController.VisualEvent(PlayerId.SECOND, Action.DRAW, CardType.BOMBCAT, false));
                var names = List.of("draw", "opponent-draw", "skip", "predict", "kit", "loss", "win");
                List<BufferedImage> frames = new ArrayList<>();
                for (int n = 0; n < events.size(); n++) {
                    var event = events.get(n);
                    boolean dead = event.card() == CardType.BOMBCAT && !event.kitUsed();
                    var hand = new ArrayList<>(ready().ownHand());
                    if (dead && event.actor() == PlayerId.FIRST) hand.remove(CardType.KIT);
                    table.reset(state(event.actor(), hand, Optional.empty(), GameStatus.IN_PROGRESS, Optional.empty()));
                    if (event.actor() == PlayerId.FIRST) {
                        if (event.kitUsed()) hand.remove(CardType.KIT);
                        else if (event.action() == Action.DRAW) hand.add(event.card());
                        else hand.remove(event.action() == Action.USE_SKIP ? CardType.SKIP : CardType.PREDICT);
                    }
                    int deck = event.action() == Action.DRAW ? 17 : 18;
                    int opponentCards = 5 + (event.actor() == PlayerId.SECOND ? event.action() == Action.DRAW && !event.kitUsed() ? 1 : -1 : 0);
                    var after = new GameStateView(PlayerId.FIRST,
                            dead ? event.actor() : event.action() == Action.USE_PREDICT ? event.actor() : event.actor().opponent(), hand, opponentCards, deck,
                            event.card() == CardType.BOMBCAT ? 3 : 4,
                            event.action() == Action.USE_PREDICT ? Optional.of(CardType.BOMBCAT) : Optional.empty(), Set.of(),
                            dead ? GameStatus.WON : GameStatus.IN_PROGRESS, dead ? Optional.of(event.actor().opponent()) : Optional.empty(),
                            event.action() == Action.USE_PREDICT ? 9 : 10);
                    int duration = table.play(after, event); var first = pixels(render(table));
                    for (int t = 0; t < duration + (dead ? 900 : 200); t += 80) {
                        table.tick(); var image = render(table); frames.add(image);
                        if (t == 480 || n == 2 && t == 80 || event.card() == CardType.BOMBCAT && (t == 1120 || t == 1360) || dead && t == 2080)
                            javax.imageio.ImageIO.write(image, "png", Path.of("target/game-feel-preview/" + names.get(n) + "-" + t + ".png").toFile());
                        clock.addAndGet(80_000_000L);
                    }
                    assertFalse(Arrays.equals(first, pixels(render(table))));
                    assertEquals(deck, after.remainingCards());
                }
                writeGif(frames, Path.of("target/game-feel-preview/actions.gif"));
            } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
        });
    }
    private static void click(TableBoard table, int x, int y) {
        table.dispatchEvent(new MouseEvent(table, MouseEvent.MOUSE_CLICKED, 0, 0, x, y, 1, false, MouseEvent.BUTTON1));
    }
    static BufferedImage render(TableBoard table) {
        table.setSize(840, 660); var image = new BufferedImage(840, 660, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics(); g.setColor(UiStyle.BACKGROUND); g.fillRect(0, 0, 840, 660); table.printAll(g); g.dispose(); return image;
    }
    private static int[] pixels(BufferedImage image) { return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth()); }
    private static void writeGif(List<BufferedImage> frames, Path output) throws java.io.IOException {
        var writer = javax.imageio.ImageIO.getImageWritersByFormatName("gif").next();
        try (var stream = javax.imageio.ImageIO.createImageOutputStream(output.toFile())) {
            writer.setOutput(stream); writer.prepareWriteSequence(null);
            for (int i = 0; i < frames.size(); i++) {
                var image = frames.get(i); var params = writer.getDefaultWriteParam();
                var meta = writer.getDefaultImageMetadata(new javax.imageio.ImageTypeSpecifier(image), params);
                String format = meta.getNativeMetadataFormatName(); var root = (javax.imageio.metadata.IIOMetadataNode) meta.getAsTree(format);
                var control = (javax.imageio.metadata.IIOMetadataNode) root.getElementsByTagName("GraphicControlExtension").item(0);
                control.setAttribute("delayTime", "8"); control.setAttribute("disposalMethod", "none");
                if (i == 0) {
                    var extensions = new javax.imageio.metadata.IIOMetadataNode("ApplicationExtensions");
                    var loop = new javax.imageio.metadata.IIOMetadataNode("ApplicationExtension"); loop.setAttribute("applicationID", "NETSCAPE"); loop.setAttribute("authenticationCode", "2.0");
                    loop.setUserObject(new byte[]{1, 0, 0}); extensions.appendChild(loop); root.appendChild(extensions);
                }
                meta.setFromTree(format, root); writer.writeToSequence(new javax.imageio.IIOImage(image, null, meta), params);
            }
            writer.endWriteSequence();
        } finally { writer.dispose(); }
    }
}
