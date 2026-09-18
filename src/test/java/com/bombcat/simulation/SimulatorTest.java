package com.bombcat.simulation;

import com.bombcat.agent.HumanAgent;
import com.bombcat.agent.LegacyAgent;
import com.bombcat.engine.*;
import org.junit.jupiter.api.Test;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Random;
import java.util.Scanner;
import static org.junit.jupiter.api.Assertions.*;

class SimulatorTest {
    @Test void seededBatchIsReproducibleAndMetricsBalance() {
        Simulator simulator = new Simulator();
        SimulationReport report = simulator.run(1000, 20260914L);
        assertEquals(report, simulator.run(1000, 20260914L));
        assertEquals(1000, report.firstWins() + report.secondWins() + report.draws());
        assertEquals(report.firstWins() + report.secondWins(), report.bombCatDeaths());
        assertTrue(report.averageCardsDrawn() > 0 && report.averageCardsDrawn() <= 29);
        assertTrue(report.averageTurns() >= report.averageCardsDrawn());
        assertTrue(report.averageTurns() <= 36); // At most 29 draws plus seven Skips.
        assertTrue(report.firstWins() > 0 && report.secondWins() > 0);
    }

    @Test void invalidGameCountsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Simulator().run(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new Simulator().run(-1, 1));
    }

    @Test void humanAndLegacyUseIdenticalEngineAndMatchLoop() {
        GameEngine engine = new GameEngine(new Random(7));
        HumanAgent human = new HumanAgent(new Scanner("3\n".repeat(100)), new PrintWriter(new StringWriter()));
        GameState result = new MatchRunner().play(engine, human, new LegacyAgent(new Random(8)));
        assertTrue(result.isGameOver());
        assertTrue(result.cardsDrawn() <= 29);
    }

    @Test void runnerDoesNotBypassEngineLegality() {
        GameEngine engine = new GameEngine(new Random(5));
        assertThrows(IllegalStateException.class,
                () -> new MatchRunner().play(engine, state -> Action.USE_SKIP, state -> Action.DRAW));
        assertEquals(0, engine.getState().cardsDrawn());
    }
}
