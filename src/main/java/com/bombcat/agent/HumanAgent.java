package com.bombcat.agent;

import com.bombcat.engine.Action;
import com.bombcat.engine.VisibleGameState;
import java.io.PrintWriter;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Scanner;

/** Terminal adapter. Input/output are injected and remain owned by the caller. */
public final class HumanAgent implements Agent {
    private final Scanner input;
    private final PrintWriter output;

    public HumanAgent(Scanner input, PrintWriter output) {
        this.input = Objects.requireNonNull(input);
        this.output = Objects.requireNonNull(output);
    }

    @Override
    public Action chooseAction(VisibleGameState state) {
        if (state.legalActions().isEmpty()) throw new IllegalStateException("No legal action");
        output.println("Player: " + state.player() + " | Hand: " + state.ownHand());
        output.println("Opponent cards: " + state.opponentHandSize()
                + " | Deck: " + state.remainingCards()
                + " | BombCats remaining: " + state.remainingBombCats());
        state.predictedCard().ifPresent(card -> output.println("Predict: " + card));
        while (true) {
            output.println("1: Skip  2: Predict  3: Draw | Legal: " + state.legalActions());
            output.flush();
            if (!input.hasNextLine()) throw new NoSuchElementException("Human input ended");
            Action action = switch (input.nextLine()) {
                case "1" -> Action.USE_SKIP;
                case "2" -> Action.USE_PREDICT;
                case "3" -> Action.DRAW;
                default -> null;
            };
            if (action != null && state.legalActions().contains(action)) return action;
            output.println("Invalid or unavailable action; try again.");
        }
    }
}
