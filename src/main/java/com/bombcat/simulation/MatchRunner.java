package com.bombcat.simulation;

import com.bombcat.agent.Agent;
import com.bombcat.engine.Action;
import com.bombcat.engine.GameEngine;
import com.bombcat.engine.GameState;
import com.bombcat.engine.PlayerId;
import java.util.Objects;
import java.util.function.Consumer;

/** Runs any two agents through the same rules and filtered observation boundary. */
public final class MatchRunner {
    public GameState play(GameEngine engine, Agent first, Agent second) {
        return playDetailed(engine, first, second).state();
    }

    public MatchResult playDetailed(GameEngine engine, Agent first, Agent second) {
        return playDetailed(engine, first, second, decision -> {});
    }

    public MatchResult playDetailed(GameEngine engine, Agent first, Agent second, Consumer<PlayedDecision> observer) {
        Objects.requireNonNull(engine);
        Objects.requireNonNull(first);
        Objects.requireNonNull(second);
        Objects.requireNonNull(observer);
        int actions = 0;
        int firstSkips = 0, secondSkips = 0, firstPredicts = 0, secondPredicts = 0;
        while (!engine.isGameOver()) {
            if (Thread.currentThread().isInterrupted()) throw new IllegalStateException("Match interrupted");
            if (++actions > 1000) throw new IllegalStateException("Match action limit exceeded");
            PlayerId player = engine.getState().currentPlayer();
            Agent agent = player == PlayerId.FIRST ? first : second;
            var view = engine.getView(player);
            long start = System.nanoTime();
            var decision = agent.chooseDecision(view);
            long latency = System.nanoTime() - start;
            Action action = decision.action();
            engine.apply(player, action);
            observer.accept(new PlayedDecision(player, view, decision, latency));
            if (action == Action.USE_SKIP) {
                if (player == PlayerId.FIRST) firstSkips++; else secondSkips++;
            } else if (action == Action.USE_PREDICT) {
                if (player == PlayerId.FIRST) firstPredicts++; else secondPredicts++;
            }
        }
        return new MatchResult(engine.getState(), firstSkips, secondSkips, firstPredicts, secondPredicts);
    }
}
