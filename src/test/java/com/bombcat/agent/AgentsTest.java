package com.bombcat.agent;

import com.bombcat.engine.*;
import org.junit.jupiter.api.Test;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Random;
import java.util.Scanner;
import java.util.Set;
import static com.bombcat.engine.Action.*;
import static com.bombcat.engine.CardType.*;
import static org.junit.jupiter.api.Assertions.*;

class AgentsTest {
    @Test void predictHasPriorityWithoutConsultingRandomness() {
        LegacyAgent agent = new LegacyAgent(new Random() {
            @Override public int nextInt(int bound) { fail("Predict must take priority"); return 0; }
        });
        assertEquals(USE_PREDICT, agent.chooseAction(view(List.of(PREDICT, SKIP), Optional.empty())));
    }

    @Test void allElevenRandomOutcomesMatchOriginalSkipThreshold() {
        int skips = 0;
        for (int roll = 0; roll < 11; roll++) {
            final int value = roll;
            LegacyAgent agent = new LegacyAgent(new Random() {
                @Override public int nextInt(int bound) { assertEquals(11, bound); return value; }
            });
            Action choice = agent.chooseAction(view(List.of(SKIP), Optional.empty()));
            assertEquals(roll > 5 ? USE_SKIP : DRAW, choice);
            if (choice == USE_SKIP) skips++;
        }
        assertEquals(5, skips);
    }

    @Test void predictionFollowUpMatchesOriginalWithoutSpendingSecondPredict() {
        LegacyAgent agent = new LegacyAgent(new Random(2));
        assertEquals(USE_SKIP, agent.chooseAction(view(List.of(PREDICT, SKIP, KIT), Optional.of(BOMBCAT))));
        assertEquals(DRAW, agent.chooseAction(view(List.of(PREDICT, KIT), Optional.of(BOMBCAT))));
        for (CardType safe : List.of(KIT, SKIP, PREDICT)) {
            assertEquals(DRAW, agent.chooseAction(view(List.of(PREDICT, SKIP), Optional.of(safe))));
        }
        assertEquals(DRAW, agent.chooseAction(view(List.of(KIT), Optional.empty())));
    }

    @Test void humanRetriesInvalidAndUnavailableInputAndReturnsSameActionType() {
        StringWriter text = new StringWriter();
        HumanAgent human = new HumanAgent(new Scanner("wrong\n1\n2\n3\n"), new PrintWriter(text));
        assertEquals(DRAW, human.chooseAction(view(List.of(KIT), Optional.empty())));
        assertEquals(3, text.toString().split("Invalid or unavailable", -1).length - 1);
    }

    @Test void humanSeesOnlyItsViewAndCanUsePredictAndSkip() {
        StringWriter text = new StringWriter();
        HumanAgent human = new HumanAgent(new Scanner("2\n1\n"), new PrintWriter(text));
        assertEquals(USE_PREDICT, human.chooseAction(view(List.of(PREDICT, SKIP), Optional.empty())));
        assertFalse(text.toString().contains("Predict: BOMBCAT"));
        assertEquals(USE_SKIP, human.chooseAction(view(List.of(SKIP), Optional.of(BOMBCAT))));
        assertTrue(text.toString().contains("Predict: BOMBCAT"));
    }

    @Test void humanEndOfInputDoesNotLoopForever() {
        HumanAgent human = new HumanAgent(new Scanner(""), new PrintWriter(new StringWriter()));
        assertThrows(NoSuchElementException.class, () -> human.chooseAction(view(List.of(KIT), Optional.empty())));
    }

    @Test void agentRejectsOutOfTurnCall() {
        GameEngine engine = new GameEngine();
        assertThrows(IllegalStateException.class,
                () -> new LegacyAgent(new Random()).chooseAction(engine.getView(PlayerId.SECOND)));
    }

    private GameStateView view(List<CardType> hand, Optional<CardType> predicted) {
        Set<Action> legal = new java.util.HashSet<>(Set.of(DRAW));
        if (hand.contains(SKIP)) legal.add(USE_SKIP);
        if (hand.contains(PREDICT)) legal.add(USE_PREDICT);
        return new GameStateView(PlayerId.FIRST, PlayerId.FIRST, hand, 3, 10, 2,
                predicted, legal, GameStatus.IN_PROGRESS, Optional.empty(), 0);
    }
}
