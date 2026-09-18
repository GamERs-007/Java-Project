package com.bombcat.simulation;

import com.bombcat.engine.GameEngine;
import java.util.ArrayList;
import java.util.Random;

/** Full ordered matchup matrix with the same per-game seeds in every matchup. */
public final class Evaluator {
    public EvaluationResult run(int gamesPerMatchup, long seed) {
        if (gamesPerMatchup <= 0) throw new IllegalArgumentException("Games must be positive");
        var games = new ArrayList<EvaluatedGame>();
        MatchRunner runner = new MatchRunner();
        for (AgentType first : AgentType.values()) {
            for (AgentType second : AgentType.values()) {
                Random seeds = new Random(seed);
                for (int game = 1; game <= gamesPerMatchup; game++) {
                    long deckSeed = seeds.nextLong(), firstSeed = seeds.nextLong(), secondSeed = seeds.nextLong();
                    MatchResult result = runner.playDetailed(new GameEngine(new Random(deckSeed)),
                            first.create(firstSeed), second.create(secondSeed));
                    games.add(new EvaluatedGame(first, second, game, deckSeed, firstSeed, secondSeed, result));
                }
            }
        }
        return new EvaluationResult(seed, games);
    }
}
