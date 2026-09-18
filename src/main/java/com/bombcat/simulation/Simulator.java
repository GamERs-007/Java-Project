package com.bombcat.simulation;

import com.bombcat.agent.LegacyAgent;
import com.bombcat.engine.GameEngine;
import com.bombcat.engine.GameState;
import com.bombcat.engine.PlayerId;
import java.util.Random;

public final class Simulator {
    public SimulationReport run(int games, long seed) {
        if (games <= 0) throw new IllegalArgumentException("Games must be positive");
        Random seeds = new Random(seed);
        int firstWins = 0, secondWins = 0, draws = 0, deaths = 0;
        long turns = 0, cardsDrawn = 0;
        MatchRunner runner = new MatchRunner();
        for (int i = 0; i < games; i++) {
            // Isolate shuffle randomness from each agent's decision randomness.
            GameEngine engine = new GameEngine(new Random(seeds.nextLong()));
            LegacyAgent first = new LegacyAgent(new Random(seeds.nextLong()));
            LegacyAgent second = new LegacyAgent(new Random(seeds.nextLong()));
            GameState result = runner.play(engine, first, second);
            if (result.winner().isEmpty()) draws++;
            else if (result.winner().get() == PlayerId.FIRST) firstWins++;
            else secondWins++;
            turns += result.completedTurns();
            cardsDrawn += result.cardsDrawn();
            deaths += result.bombCatDeaths();
        }
        return new SimulationReport(games, seed, firstWins, secondWins, draws,
                turns, cardsDrawn, deaths);
    }
}
