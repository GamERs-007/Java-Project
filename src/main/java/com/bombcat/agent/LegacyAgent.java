package com.bombcat.agent;

import com.bombcat.engine.Action;
import com.bombcat.engine.CardType;
import com.bombcat.engine.VisibleGameState;
import java.util.Objects;
import java.util.Random;

/** Original computer policy, using only its own hand and a paid Predict result. */
public final class LegacyAgent implements Agent {
    private final Random random;

    public LegacyAgent(Random random) { this.random = Objects.requireNonNull(random); }

    @Override
    public Action chooseAction(VisibleGameState state) {
        if (state.legalActions().isEmpty()) {
            throw new IllegalStateException("Agent has no legal action");
        }
        // Finish the original Predict sequence before considering another Predict.
        if (state.predictedCard().isPresent()) {
            return state.predictedCard().get() == CardType.BOMBCAT
                    && state.legalActions().contains(Action.USE_SKIP)
                    ? Action.USE_SKIP : Action.DRAW;
        }
        if (state.legalActions().contains(Action.USE_PREDICT)) return Action.USE_PREDICT;
        if (state.legalActions().contains(Action.USE_SKIP) && random.nextInt(11) > 5) {
            return Action.USE_SKIP;
        }
        return Action.DRAW;
    }
}
