package com.bombcat.agent;

import com.bombcat.engine.Action;
import com.bombcat.engine.CardType;
import com.bombcat.engine.VisibleGameState;
import java.util.Locale;
import java.util.Objects;
import static com.bombcat.engine.Action.*;

/** Fixed, deterministic heuristics. No training, hidden state, or engine reference. */
public final class StrategicAgent implements Agent {
    @Override
    public Action chooseAction(VisibleGameState state) { return chooseDecision(state).action(); }

    @Override
    public ActionDecision chooseDecision(VisibleGameState state) {
        Objects.requireNonNull(state);
        if (state.legalActions().isEmpty()) throw new IllegalStateException("Agent has no legal action");
        long kits = state.ownHand().stream().filter(card -> card == CardType.KIT).count();
        boolean skip = state.legalActions().contains(USE_SKIP);
        boolean predict = state.legalActions().contains(USE_PREDICT);
        double risk = (double) state.remainingBombCats() / state.remainingCards();
        String odds = String.format(Locale.ROOT, "%d/%d (%.1f%%)",
                state.remainingBombCats(), state.remainingCards(), 100 * risk);

        if (state.predictedCard().isPresent()) {
            if (state.predictedCard().get() != CardType.BOMBCAT) {
                return decision(DRAW, "Predict revealed a safe card; draw it and save defensive cards.");
            }
            return knownBomb(skip, kits, "Predict revealed BombCat");
        }
        if (state.remainingBombCats() == 0) {
            return decision(DRAW, "No BombCats remain; drawing is safe.");
        }
        if (state.remainingBombCats() == state.remainingCards()) {
            return knownBomb(skip, kits, "Every remaining card is BombCat (" + odds + ")");
        }
        if (!skip) {
            return decision(DRAW, "Bomb probability is " + odds + "; no Skip is available. "
                    + (kits > 0 ? "A Kit protects this draw." : "The risk is unavoidable without a Skip.")
                    + (predict ? " Save Predict because its result cannot change the action." : ""));
        }
        if (predict) {
            return decision(USE_PREDICT, "Bomb probability is " + odds
                    + "; Predict lets us draw a safe card or use Skip on a BombCat. "
                    + (kits == 0 ? "Without a Kit, a BombCat would be fatal." : "This can preserve a Kit."));
        }
        // Fixed before evaluation: no-Kit draws risk death; Kits permit more risk.
        double threshold = kits == 0 ? 0.25 : (double) kits / (kits + 1);
        String cutoff = String.format(Locale.ROOT, "%.1f%%", threshold * 100);
        if (risk >= threshold) {
            return decision(USE_SKIP, "Bomb probability is " + odds + ", at or above the " + cutoff
                    + " threshold with " + kits + " Kit(s); "
                    + (kits == 0 ? "avoid a potentially fatal draw." : "preserve our Kits."));
        }
        return decision(DRAW, "Bomb probability is " + odds + ", below the " + cutoff
                + " threshold with " + kits + " Kit(s); save Skip for greater danger. "
                + (kits == 0 ? "This accepts a nonzero risk of death." : "A Kit protects this draw."));
    }

    private ActionDecision knownBomb(boolean skip, long kits, String evidence) {
        if (skip) return decision(USE_SKIP, evidence + "; avoid it using Skip.");
        return decision(DRAW, evidence + "; no Skip is available. "
                + (kits > 0 ? "Use a Kit to survive." : "No action can prevent this fatal draw."));
    }

    private ActionDecision decision(Action action, String reason) { return new ActionDecision(action, reason); }
}
