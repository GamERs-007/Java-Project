package com.bombcat.engine;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import static com.bombcat.engine.CardType.*;
import static com.bombcat.engine.PlayerId.*;
import static org.junit.jupiter.api.Assertions.*;

class GameEngineTest {
    @Test void originalDistributionAndGuaranteedOpeningSkip() {
        for (int seed = 0; seed < 100; seed++) {
            Deck deck = Deck.shuffled(new Random(seed));
            assertEquals(29, deck.size());
            assertEquals(7, deck.count(BOMBCAT));
            assertEquals(6, deck.count(KIT));
            assertEquals(7, deck.count(SKIP));
            assertEquals(9, deck.count(PREDICT));
            assertEquals(SKIP, deck.draw());
        }
    }

    @Test void initialHandsAndFirstTurnMatchOriginal() {
        GameEngine engine = new GameEngine(new Random(4));
        assertEquals(List.of(KIT), engine.getView(FIRST).ownHand());
        assertEquals(List.of(KIT), engine.getView(SECOND).ownHand());
        assertEquals(FIRST, engine.getState().currentPlayer());
        assertEquals(Set.of(Action.DRAW), engine.getLegalActions(FIRST));
        assertTrue(engine.getLegalActions(SECOND).isEmpty());
        assertEquals(SKIP, engine.drawCard(FIRST));
        assertEquals(SECOND, engine.getState().currentPlayer());
    }

    @Test void ordinaryDrawAppendsExactlyOneCardAndPassesTurn() {
        GameEngine engine = fixture(List.of(PREDICT, KIT), List.of(KIT), List.of(KIT));
        assertEquals(PREDICT, engine.drawCard(FIRST));
        assertEquals(List.of(KIT, PREDICT), engine.getView(FIRST).ownHand());
        assertEquals(1, engine.getState().remainingCards());
        assertEquals(1, engine.getState().cardsDrawn());
        assertEquals(1, engine.getState().completedTurns());
        assertEquals(SECOND, engine.getState().currentPlayer());
    }

    @Test void bombAutomaticallyConsumesFirstKitAndIsNeverReinserted() {
        GameEngine engine = fixture(List.of(BOMBCAT, PREDICT), List.of(SKIP, KIT, PREDICT, KIT), List.of(KIT));
        engine.drawCard(FIRST);
        assertEquals(List.of(SKIP, PREDICT, KIT), engine.getView(FIRST).ownHand());
        assertEquals(1, engine.getState().remainingCards());
        assertEquals(0, engine.getView(FIRST).remainingBombCats());
        assertFalse(engine.isGameOver());
    }

    @Test void eitherParticipantLosesWithoutKitEvenOnLastCard() {
        for (PlayerId loser : PlayerId.values()) {
            GameEngine engine = new GameEngine(List.of(BOMBCAT), List.of(), List.of(), loser);
            engine.drawCard(loser);
            assertEquals(GameStatus.WON, engine.getState().status());
            assertEquals(loser.opponent(), engine.getWinner().orElseThrow());
            assertEquals(List.of(BOMBCAT), engine.getView(loser).ownHand());
            assertEquals(1, engine.getState().bombCatDeaths());
        }
    }

    @Test void skipConsumesOneCardAndPassesWithoutDrawing() {
        GameEngine engine = fixture(List.of(BOMBCAT), List.of(SKIP, KIT, SKIP), List.of(KIT));
        engine.useSkip(FIRST);
        assertEquals(List.of(KIT, SKIP), engine.getView(FIRST).ownHand());
        assertEquals(1, engine.getState().remainingCards());
        assertEquals(0, engine.getState().cardsDrawn());
        assertEquals(1, engine.getState().completedTurns());
        assertEquals(SECOND, engine.getState().currentPlayer());
    }

    @Test void predictConsumesOneCardRevealsOnlyTopAndKeepsTurn() {
        GameEngine engine = fixture(List.of(BOMBCAT, SKIP), List.of(PREDICT, KIT, PREDICT), List.of(KIT));
        engine.usePredict(FIRST);
        assertEquals(List.of(KIT, PREDICT), engine.getView(FIRST).ownHand());
        assertEquals(BOMBCAT, engine.getView(FIRST).predictedCard().orElseThrow());
        assertTrue(engine.getView(SECOND).predictedCard().isEmpty());
        assertEquals(FIRST, engine.getState().currentPlayer());
        assertEquals(2, engine.getState().remainingCards());
        assertEquals(0, engine.getState().completedTurns());
        assertEquals(0, engine.getState().cardsDrawn());
        engine.usePredict(FIRST);
        assertEquals(BOMBCAT, engine.getView(FIRST).predictedCard().orElseThrow());
        assertEquals(BOMBCAT, engine.drawCard(FIRST));
        assertTrue(engine.getView(FIRST).predictedCard().isEmpty());
        assertTrue(engine.getView(SECOND).predictedCard().isEmpty());
    }

    @Test void skipDoesNotTransferPredictionToOpponent() {
        GameEngine engine = fixture(List.of(BOMBCAT), List.of(PREDICT, SKIP), List.of(KIT));
        engine.usePredict(FIRST);
        engine.useSkip(FIRST);
        assertTrue(engine.getView(FIRST).predictedCard().isEmpty());
        assertTrue(engine.getView(SECOND).predictedCard().isEmpty());
    }

    @Test void survivingLastCardIsDrawIncludingApprovedPredictRepair() {
        for (PlayerId player : PlayerId.values()) {
            for (CardType last : List.of(KIT, BOMBCAT)) {
                GameEngine engine = new GameEngine(List.of(last), List.of(KIT, PREDICT),
                        List.of(KIT, PREDICT), player);
                engine.usePredict(player);
                engine.drawCard(player);
                assertEquals(GameStatus.DRAW, engine.getState().status());
                assertTrue(engine.getWinner().isEmpty());
                assertEquals(0, engine.getState().bombCatDeaths());
            }
        }
    }

    @Test void illegalActionsDoNotMutateState() {
        GameEngine engine = fixture(List.of(KIT), List.of(KIT), List.of(KIT));
        GameState before = engine.getState();
        GameStateView handBefore = engine.getView(FIRST);
        assertThrows(IllegalStateException.class, () -> engine.useSkip(FIRST));
        assertThrows(IllegalStateException.class, () -> engine.usePredict(FIRST));
        assertThrows(IllegalStateException.class, () -> engine.drawCard(SECOND));
        assertEquals(before, engine.getState());
        assertEquals(handBefore, engine.getView(FIRST));
        engine.drawCard(FIRST);
        GameState finished = engine.getState();
        for (Action action : Action.values()) {
            assertThrows(IllegalStateException.class, () -> engine.apply(SECOND, action));
        }
        assertEquals(finished, engine.getState());
        assertTrue(engine.getLegalActions(FIRST).isEmpty());
    }

    @Test void viewsAreDetachedImmutableAndDoNotDistinguishHiddenWorlds() {
        GameEngine a = fixture(List.of(BOMBCAT, KIT, SKIP), List.of(KIT, PREDICT), List.of(SKIP));
        GameEngine b = fixture(List.of(SKIP, BOMBCAT, KIT), List.of(KIT, PREDICT), List.of(PREDICT));
        assertEquals(a.getView(FIRST), b.getView(FIRST));
        GameStateView old = a.getView(FIRST);
        assertThrows(UnsupportedOperationException.class, () -> old.ownHand().add(SKIP));
        assertThrows(UnsupportedOperationException.class, () -> old.legalActions().clear());
        a.usePredict(FIRST);
        b.usePredict(FIRST);
        assertTrue(old.predictedCard().isEmpty());
        assertEquals(List.of(KIT, PREDICT), old.ownHand());
        assertEquals(BOMBCAT, a.getView(FIRST).predictedCard().orElseThrow());
        assertEquals(SKIP, b.getView(FIRST).predictedCard().orElseThrow());
    }

    @Test void viewConstructorDefensivelyCopiesCallerCollections() {
        GameStateView original = new GameEngine().getView(FIRST);
        List<CardType> hand = new ArrayList<>(original.ownHand());
        GameStateView copy = new GameStateView(FIRST, FIRST, hand, 1, 29, 7,
                original.predictedCard(), original.legalActions(), original.status(),
                original.winner(), 0);
        hand.clear();
        assertEquals(List.of(KIT), copy.ownHand());
    }

    @Test void resetClearsHandsPredictionCountersAndWinner() {
        GameEngine engine = fixture(List.of(BOMBCAT), List.of(PREDICT), List.of(KIT));
        engine.usePredict(FIRST);
        engine.reset();
        assertTrue(engine.getView(FIRST).predictedCard().isEmpty());
        assertEquals(List.of(KIT), engine.getView(FIRST).ownHand());
        GameEngine terminal = fixture(List.of(BOMBCAT), List.of(), List.of());
        terminal.drawCard(FIRST);
        terminal.reset();
        assertFalse(terminal.isGameOver());
        assertTrue(terminal.getWinner().isEmpty());
        assertEquals(FIRST, terminal.getState().currentPlayer());
        assertEquals(0, terminal.getState().cardsDrawn());
        assertEquals(0, terminal.getState().completedTurns());
        assertEquals(0, terminal.getState().bombCatDeaths());
        assertEquals(29, terminal.getState().remainingCards());
        assertEquals(List.of(KIT), terminal.getView(SECOND).ownHand());
        assertEquals(SKIP, terminal.drawCard(FIRST));
    }

    @Test void originalRulesTranscriptCoversPredictSkipDefuseAndDeath() {
        GameEngine engine = fixture(List.of(SKIP, PREDICT, BOMBCAT, BOMBCAT, KIT, BOMBCAT),
                List.of(KIT), List.of(KIT));
        engine.drawCard(FIRST);   // Human collects the opening Skip.
        engine.drawCard(SECOND);  // Computer collects Predict.
        engine.useSkip(FIRST);
        engine.usePredict(SECOND);
        assertEquals(BOMBCAT, engine.getView(SECOND).predictedCard().orElseThrow());
        engine.drawCard(SECOND);  // Computer spends its starting Kit.
        assertEquals(List.of(), engine.getView(SECOND).ownHand());
        engine.drawCard(FIRST);   // Human spends its starting Kit.
        engine.drawCard(SECOND);  // Computer collects a Kit.
        engine.drawCard(FIRST);   // Human dies before empty-deck draw handling.
        assertEquals(SECOND, engine.getWinner().orElseThrow());
        assertEquals(6, engine.getState().cardsDrawn());
        assertEquals(7, engine.getState().completedTurns());
    }

    private static GameEngine fixture(List<CardType> deck, List<CardType> first, List<CardType> second) {
        return new GameEngine(deck, first, second, FIRST);
    }
}
