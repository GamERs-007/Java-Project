package com.bombcat.simulation;

import com.bombcat.engine.GameState;

/** Counts only actions successfully applied by the engine. */
public record MatchResult(GameState state, int firstSkipUses, int secondSkipUses,
                          int firstPredictUses, int secondPredictUses) {
    public int skipUses() { return firstSkipUses + secondSkipUses; }
    public int predictUses() { return firstPredictUses + secondPredictUses; }
}
