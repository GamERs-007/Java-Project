package com.bombcat.engine;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Read-only agent boundary; the only implementation is the detached immutable snapshot. */
public sealed interface VisibleGameState permits GameStateView {
    PlayerId player();
    PlayerId currentPlayer();
    List<CardType> ownHand();
    int opponentHandSize();
    int remainingCards();
    long remainingBombCats();
    Optional<CardType> predictedCard();
    Set<Action> legalActions();
    GameStatus status();
    Optional<PlayerId> winner();
    int completedTurns();
    default boolean has(CardType card) { return ownHand().contains(card); }
}
