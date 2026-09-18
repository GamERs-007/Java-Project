package com.bombcat.ui;

import com.bombcat.ai.BombCatAI;
import com.bombcat.engine.*;
import org.junit.jupiter.api.Test;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class GameControllerTest {
    @Test void completeGamesMatchTheEngineWithoutPresentationChangingRules() throws Exception {
        var ai = BombCatAI.loadDefault(); int bombs = 0, saves = 0, skips = 0, peeks = 0;
        for (long seed = 0; seed < 100; seed++) {
            var controller = new GameController(seed, ai); var expected = new GameEngine(new Random(seed));
            int decisions = 0;
            while (!expected.isGameOver()) {
                assertTrue(++decisions < 100);
                var player = expected.getState().currentPlayer();
                var action = ai.chooseAction(expected.getView(player));
                var before = controller.state();
                if (player == PlayerId.FIRST) controller.humanAction(action);
                else {
                    var result = controller.prepare().compute();
                    assertEquals(before, controller.state(), "Background computation must not mutate the engine");
                    assertTrue(controller.accept(result)); assertFalse(controller.accept(result));
                }
                expected.apply(player, action); assertEquals(expected.getState(), controller.state());
                var visual = controller.visualEvent(PlayerId.FIRST);
                if (player == PlayerId.SECOND && visual.card() != CardType.BOMBCAT) assertNull(visual.card());
                if (visual.card() == CardType.BOMBCAT) bombs++;
                if (visual.kitUsed()) saves++;
                if (action == Action.USE_SKIP) skips++;
                if (action == Action.USE_PREDICT) peeks++;
            }
        }
        assertTrue(bombs > 0 && saves > 0 && skips > 0 && peeks > 0, "Exercise each card rule with the saved AI");
    }
    @Test void restartRejectsAnOldWorkerResult() {
        var controller = new GameController(1, state -> Action.DRAW);
        var initial = controller.state(); controller.humanAction(Action.DRAW);
        var pending = controller.prepare(); controller.restart();
        assertFalse(controller.accept(pending.compute())); assertEquals(initial, controller.state());
    }
    @Test void illegalAiActionCannotAlterTheGame() {
        var controller = new GameController(2, state -> Action.USE_PREDICT);
        controller.humanAction(Action.DRAW); var before = controller.state();
        assertThrows(IllegalStateException.class, () -> controller.accept(controller.prepare().compute()));
        assertEquals(before, controller.state());
    }
}
