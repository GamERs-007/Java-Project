package com.bombcat.ai;

import com.bombcat.engine.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class BombCatAITest {
    @TempDir Path temp;
    @Test void bundledPolicyIsTrainedAndMatchesSavedPolicy() throws Exception {
        var bundled = QPolicy.load(BombCatAI.class.getResourceAsStream("/ai/bombcat-policy.csv"));
        assertEquals(1_000_000, bundled.episodes());
        assertTrue(bundled.learnedStates() > 1000);
        var loaded = new BombCatAI(bundled);
        var first = new GameEngine(new Random(45)); var second = new GameEngine(new Random(45));
        while (!first.isGameOver()) {
            var actor = first.getState().currentPlayer(); var view = first.getView(actor);
            var action = loaded.chooseAction(view);
            assertTrue(view.legalActions().contains(action));
            assertEquals(action, loaded.chooseAction(second.getView(actor)));
            first.apply(actor, action); second.apply(actor, action);
        }
        assertEquals(first.getState(), second.getState());
        bundled.save(temp.resolve("policy.csv"));
        assertEquals(bundled.learnedStates(), QPolicy.load(temp.resolve("policy.csv")).learnedStates());
    }
    @Test void illegalActionsStayMaskedEvenIfTheyHaveTheLargestValue() {
        var engine = new GameEngine(new Random(1)); var view = engine.getView(PlayerId.FIRST);
        double[] values = new double[QPolicy.SIZE];
        int offset = AIState.from(view).index() * QPolicy.ACTIONS;
        values[offset + Action.USE_SKIP.ordinal()] = 1;
        values[offset + Action.USE_PREDICT.ordinal()] = 1;
        assertEquals(Action.DRAW, new QPolicy(values, new int[QPolicy.SIZE], 1, 1).choose(view));
    }
    @Test void seededTrainingSavesIdenticalTables() throws Exception {
        var first = AITrainer.train(1000, 55, n -> {});
        var second = AITrainer.train(1000, 55, n -> {});
        first.save(temp.resolve("a.csv")); second.save(temp.resolve("b.csv"));
        assertEquals(-1, Files.mismatch(temp.resolve("a.csv"), temp.resolve("b.csv")));
    }
}
