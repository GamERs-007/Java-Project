package com.bombcat.ui;

import com.bombcat.agent.Agent;
import com.bombcat.engine.*;
import java.util.Objects;
import java.util.Random;

/** Owns rules and resolves moves; animation receives only detached observations. */
public final class GameController {
    public record Pending(long revision, VisibleGameState view, Agent agent) {
        public Result compute() { return new Result(this, agent.chooseAction(view)); }
    }
    public record Result(Pending pending, Action action) {}
    public record VisualEvent(PlayerId actor, Action action, CardType card, boolean kitUsed) {}
    private GameEngine engine;
    private final Agent ai;
    private final long seed;
    private long revision;
    private VisualEvent lastEvent;

    public GameController(long seed, Agent ai) {
        this.seed = seed; this.ai = Objects.requireNonNull(ai); restart();
    }
    public void restart() { engine = new GameEngine(new Random(seed)); revision++; lastEvent = null; }
    public VisibleGameState view(PlayerId player) { return engine.getView(player); }
    public GameState state() { return engine.getState(); }
    public void humanAction(Action action) {
        if (state().currentPlayer() != PlayerId.FIRST) throw new IllegalStateException("AI Cat is still playing.");
        apply(PlayerId.FIRST, action);
    }
    public Pending prepare() {
        if (state().isGameOver() || state().currentPlayer() != PlayerId.SECOND) throw new IllegalStateException("No AI Cat turn.");
        return new Pending(revision, view(PlayerId.SECOND), ai);
    }
    public boolean accept(Result result) {
        if (result.pending().revision() != revision || result.pending().agent() != ai
                || state().isGameOver() || state().currentPlayer() != PlayerId.SECOND) return false;
        apply(PlayerId.SECOND, result.action()); return true;
    }
    public VisualEvent visualEvent(PlayerId observer) {
        if (lastEvent == null) return null;
        CardType card = lastEvent.card();
        return new VisualEvent(lastEvent.actor(), lastEvent.action(),
                lastEvent.actor() == observer || card == CardType.BOMBCAT ? card : null, lastEvent.kitUsed());
    }
    private void apply(PlayerId player, Action action) {
        long kits = view(player).ownHand().stream().filter(c -> c == CardType.KIT).count();
        CardType card = null;
        if (action == Action.DRAW) card = engine.drawCard(player);
        else engine.apply(player, action);
        boolean kitUsed = view(player).ownHand().stream().filter(c -> c == CardType.KIT).count() < kits;
        lastEvent = new VisualEvent(player, action, card, kitUsed); revision++;
    }
}
