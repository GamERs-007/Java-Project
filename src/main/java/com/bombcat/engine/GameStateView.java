package com.bombcat.engine;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Detached, immutable information available to one participant.
 * No engine, deck, opponent hand, RNG, or seed is reachable through this view.
 */
public record GameStateView(PlayerId player, PlayerId currentPlayer,
                            List<CardType> ownHand, int opponentHandSize,
                            int remainingCards, long remainingBombCats,
                            Optional<CardType> predictedCard,
                            Set<Action> legalActions, GameStatus status,
                            Optional<PlayerId> winner, int completedTurns) implements VisibleGameState {
    public GameStateView {
        ownHand = List.copyOf(ownHand);
        legalActions = Set.copyOf(legalActions);
    }

    public boolean has(CardType card) { return ownHand.contains(card); }
}
