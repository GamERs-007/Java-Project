package com.bombcat.agent;

import com.bombcat.engine.*;
import org.junit.jupiter.api.Test;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import static com.bombcat.engine.Action.*;
import static com.bombcat.engine.CardType.*;
import static org.junit.jupiter.api.Assertions.*;

class StrategicAgentTest {
    private final StrategicAgent agent = new StrategicAgent();

    @Test void safePredictionOverridesHighPublicRisk() {
        var decision = agent.chooseDecision(view(10, 9, List.of(SKIP, PREDICT), KIT));
        assertEquals(DRAW, decision.action());
        assertTrue(decision.reason().contains("safe"));
    }

    @Test void predictedBombIsSkippedEvenWithKitsAndMorePredicts() {
        var decision = agent.chooseDecision(view(10, 1, List.of(KIT, KIT, SKIP, PREDICT), BOMBCAT));
        assertEquals(USE_SKIP, decision.action());
        assertTrue(decision.reason().contains("Predict revealed BombCat"));
    }

    @Test void unavoidableBombExplainsSurvivalOrDeath() {
        assertTrue(agent.chooseDecision(view(4, 1, List.of(KIT), BOMBCAT)).reason().contains("survive"));
        var fatal = agent.chooseDecision(view(4, 1, List.of(PREDICT), BOMBCAT));
        assertEquals(DRAW, fatal.action());
        assertTrue(fatal.reason().contains("fatal"));
    }

    @Test void certainSafeAndCertainBombDoNotWastePredict() {
        assertEquals(DRAW, agent.chooseAction(view(10, 0, List.of(SKIP, PREDICT), null)));
        assertEquals(USE_SKIP, agent.chooseAction(view(1, 1, List.of(SKIP, PREDICT), null)));
        assertEquals(DRAW, agent.chooseAction(view(1, 1, List.of(KIT, PREDICT), null)));
    }

    @Test void predictionIsUsedOnlyWhenItCanChangeTheAction() {
        var useful = agent.chooseDecision(view(20, 7, List.of(SKIP, PREDICT), null));
        assertEquals(USE_PREDICT, useful.action());
        assertTrue(useful.reason().contains("7/20 (35.0%)"));
        assertTrue(useful.reason().contains("fatal"));
        var wasteful = agent.chooseDecision(view(20, 7, List.of(PREDICT), null));
        assertEquals(DRAW, wasteful.action());
        assertTrue(wasteful.reason().contains("cannot change"));
    }

    @Test void riskThresholdRespondsToDeckSizeAndKitReserves() {
        assertEquals(DRAW, agent.chooseAction(view(10, 2, List.of(SKIP), null)));
        assertEquals(USE_SKIP, agent.chooseAction(view(8, 2, List.of(SKIP), null)));
        assertEquals(DRAW, agent.chooseAction(view(8, 2, List.of(SKIP, KIT), null)));
        assertEquals(USE_SKIP, agent.chooseAction(view(4, 2, List.of(SKIP, KIT), null)));
        assertEquals(DRAW, agent.chooseAction(view(4, 2, List.of(SKIP, KIT, KIT), null)));
    }

    @Test void everyDecisionIsLegalRepeatableAndExplained() {
        for (int n = 1; n <= 29; n++) {
            for (int bombs = 0; bombs <= Math.min(7, n); bombs++) {
                for (var hand : List.of(List.<CardType>of(), List.of(KIT), List.of(SKIP),
                        List.of(PREDICT), List.of(KIT, SKIP, PREDICT))) {
                    var state = view(n, bombs, hand, null);
                    var decision = agent.chooseDecision(state);
                    assertTrue(state.legalActions().contains(decision.action()));
                    assertFalse(decision.reason().isBlank());
                    assertEquals(decision, agent.chooseDecision(state));
                    assertEquals(decision.action(), agent.chooseAction(state));
                }
            }
        }
    }

    @Test void rejectsOutOfTurnAndFinishedViews() {
        GameEngine engine = new GameEngine();
        assertThrows(IllegalStateException.class, () -> agent.chooseDecision(engine.getView(PlayerId.SECOND)));
        while (!engine.isGameOver()) engine.drawCard(engine.getState().currentPlayer());
        assertThrows(IllegalStateException.class, () -> agent.chooseDecision(engine.getView(PlayerId.FIRST)));
    }

    @Test void explanationsAreRequiredAndLegacyFunctionalInterfaceStillWorks() {
        assertThrows(IllegalArgumentException.class, () -> new ActionDecision(DRAW, " "));
        Agent existing = state -> DRAW;
        assertEquals(DRAW, existing.chooseDecision(view(1, 0, List.of(), null)).action());
    }

    private GameStateView view(int deck, int bombs, List<CardType> hand, CardType prediction) {
        var actions = EnumSet.of(DRAW);
        if (hand.contains(SKIP)) actions.add(USE_SKIP);
        if (hand.contains(PREDICT)) actions.add(USE_PREDICT);
        return new GameStateView(PlayerId.FIRST, PlayerId.FIRST, hand, 3, deck, bombs,
                Optional.ofNullable(prediction), actions, GameStatus.IN_PROGRESS, Optional.empty(), 4);
    }
}
