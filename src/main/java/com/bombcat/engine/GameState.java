package com.bombcat.engine;

import java.util.Optional;

/** Public match summary, with no hands or hidden deck contents. */
public record GameState(PlayerId currentPlayer, GameStatus status,
                        Optional<PlayerId> winner, int remainingCards,
                        int completedTurns, int cardsDrawn, int bombCatDeaths) {
    public boolean isGameOver() { return status != GameStatus.IN_PROGRESS; }
}
