package com.bombcat.engine;

import com.bombcat.ai.BombCatAI;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.nio.file.*;
import static com.bombcat.engine.PartyCard.*;
import static org.junit.jupiter.api.Assertions.*;

class PartyGameTest {
    private PartyGame fixture(List<PartyCard> a,List<PartyCard> b,List<PartyCard> c,PartyCard... deck) {
        return new PartyGame(List.of(a,b,c),List.of(deck));
    }
    @Test void openingPileHasTenCardsPerCatAndExactly20PercentBombsAfterDealing() {
        int prior=0;
        for(int n=2;n<=5;n++) {
            var config=PartyDeck.configuration(n); int total=config.values().stream().mapToInt(Integer::intValue).sum();
            assertTrue(total>prior); prior=total;
            assertEquals(n*12,total);
            assertEquals(n*2,config.get(BOMBCAT));
            assertEquals(n*10,total-n*2);
            assertEquals(total-n*2,config.get(BOMBCAT)*5);
            for(var card:PartyCard.values())assertTrue(config.get(card)>0 || n==2 && card==REVERSE);
            for(int seed=0;seed<100;seed++) {
                var game=new PartyGame(n,seed);
                assertEquals(total-n*2,game.view(0).deckSize());
                assertEquals(config.get(BOMBCAT),game.view(0).bombsRemaining());
                assertEquals(20.0,game.view(0).bombRisk(),.000001);
                for(int i=0;i<n;i++) { assertEquals(List.of(KIT,CATNAP),game.view(i).hand()); assertEquals(2,game.view(i).players().get(i).cardCount()); }
            }
        }
    }
    private static void end(PartyGame g,int id){g.apply(id,PartyGame.Move.endTurn());}
    @Test void savedBombGoesToBottomWithoutReorderingRemainingCards() throws Exception {
        for(var defense:List.of(KIT,NINE_LIVES))for(int count:new int[]{0,1,4}) {
            var remaining=List.of(PREDICT,STEAL,REVERSE,SHUFFLE).subList(0,count);
            var pile=new ArrayList<PartyCard>();pile.add(BOMBCAT);pile.addAll(remaining);
            var g=new PartyGame(List.of(List.of(defense),List.of(),List.of()),pile);
            g.apply(0,PartyGame.Move.draw());
            if(defense==KIT)g.apply(0,PartyGame.Move.play(KIT));else g.advanceTime(0);
            var expected=new ArrayList<>(remaining);expected.add(BOMBCAT);
            var field=PartyGame.class.getDeclaredField("deck");field.setAccessible(true);
            assertEquals(expected,field.get(g));assertEquals(0,g.explosions());
        }
    }
    @Test void aiSwapsOnlyForStrictlyMoreCardsAndAlwaysTargetsTheLargestHand() {
        for(int seed=0;seed<80;seed++) {
            var profitable=fixture(List.of(SWAP,KIT),Collections.nCopies(3,KIT),Collections.nCopies(6,PREDICT),PREDICT,BOMBCAT,BOMBCAT);
            assertEquals(new PartyGame.Move(SWAP,2),BombCatAI.choosePartyAction(profitable.view(0),new Random(seed)));
            for(int opponentCount:new int[]{0,1,2}) {
                var noGain=fixture(List.of(SWAP,KIT),Collections.nCopies(opponentCount,KIT),List.of(),PREDICT,BOMBCAT,BOMBCAT);
                assertNotEquals(SWAP,BombCatAI.choosePartyAction(noGain.view(0),new Random(seed)).card());
            }
        }
    }
    @Test void aiUsesItsPeekInsteadOfWastingSafeCardsOrDrawingKnownBombs() {
        var safe=fixture(List.of(PREDICT,PREDICT,SHUFFLE,REPOSITION,CATNAP),List.of(),List.of(),KIT,BOMBCAT,BOMBCAT);
        safe.apply(0,PartyGame.Move.play(PREDICT));
        assertEquals(PartyGame.Move.draw(),BombCatAI.choosePartyAction(safe.view(0),new Random(1)));
        var threat=fixture(List.of(PREDICT,CATNAP),List.of(),List.of(),BOMBCAT,BOMBCAT);
        threat.apply(0,PartyGame.Move.play(PREDICT));
        assertEquals(PartyGame.Move.play(CATNAP),BombCatAI.choosePartyAction(threat.view(0),new Random(1)));
        var bury=fixture(List.of(PREDICT,REPOSITION,CATNAP),List.of(),List.of(),BOMBCAT,KIT,BOMBCAT);
        bury.apply(0,PartyGame.Move.play(PREDICT));
        assertEquals(PartyGame.Move.play(REPOSITION),BombCatAI.choosePartyAction(bury.view(0),new Random(1)));
    }
    @Test void aiUsesPublicCountsRatherThanHiddenCardIdentities() {
        var a=fixture(List.of(SWAP,KIT),Collections.nCopies(5,KIT),Collections.nCopies(3,PREDICT),BOMBCAT,BOMBCAT);
        var b=fixture(List.of(SWAP,KIT),Collections.nCopies(5,PREDICT),Collections.nCopies(3,KIT),KIT,BOMBCAT,BOMBCAT);
        assertEquals(BombCatAI.choosePartyAction(a.view(0),new Random(7)),BombCatAI.choosePartyAction(b.view(0),new Random(7)));
    }
    @Test void nineLivesAutomaticallySavesWithoutOtherDefenseButKeepsKitAndPassPriority() {
        var g=fixture(List.of(NINE_LIVES,NINE_LIVES),List.of(),List.of(),BOMBCAT,BOMBCAT);
        g.apply(0,PartyGame.Move.draw());g.advanceTime(0);
        assertEquals("NINE_LIVES",g.event().kind());assertEquals(List.of(NINE_LIVES),g.view(0).hand());
        assertEquals(-1,g.view(0).bombOwner());assertEquals(1,g.view(0).current());assertEquals(0,g.explosions());
        for(var defense:List.of(KIT,PASS_BOMB)) {
            var h=fixture(List.of(NINE_LIVES,defense),List.of(),List.of(),BOMBCAT,BOMBCAT);
            h.apply(0,PartyGame.Move.draw());h.advanceTime(1);
            assertEquals(0,h.view(0).bombOwner());assertTrue(h.view(0).hand().contains(NINE_LIVES));
            h.advanceTime(14999);assertEquals("NINE_LIVES",h.event().kind());assertEquals(List.of(defense),h.view(0).hand());
        }
        var passed=fixture(List.of(PASS_BOMB),List.of(NINE_LIVES),List.of(),BOMBCAT,BOMBCAT);
        passed.apply(0,PartyGame.Move.draw());passed.apply(0,PartyGame.Move.play(PASS_BOMB));passed.advanceTime(0);
        assertEquals(1,passed.event().actor());assertEquals("NINE_LIVES",passed.event().kind());
    }
    @Test void unprotectedBombCanEndImmediatelyAndAiChoosesIt() {
        var g=fixture(List.of(),List.of(),List.of(),BOMBCAT,BOMBCAT);
        g.apply(0,PartyGame.Move.draw());
        assertEquals(Set.of(PartyGame.Move.endTurn()),g.view(0).legalMoves());
        assertEquals(PartyGame.Move.endTurn(),BombCatAI.choosePartyAction(g.view(0),new Random(42)));
        end(g,0);assertEquals(1,g.explosions());assertFalse(g.view(0).players().get(0).alive());
        assertEquals(1,g.view(0).current());assertEquals("EXPLODE",g.event().kind());
        for(var defense:List.of(KIT,PASS_BOMB,NINE_LIVES)) {
            var protectedGame=fixture(List.of(defense),List.of(),List.of(),BOMBCAT,BOMBCAT);
            protectedGame.apply(0,PartyGame.Move.draw());
            assertFalse(protectedGame.view(0).legalMoves().contains(PartyGame.Move.endTurn()));
        }
        var forced=fixture(List.of(PICK_PLAYER),List.of(),List.of(),BOMBCAT,BOMBCAT);
        forced.apply(0,new PartyGame.Move(PICK_PLAYER,1));end(forced,1);
        assertFalse(forced.view(0).players().get(1).alive());assertEquals(0,forced.view(0).current());
    }
    @Test void unprotectedBombKeepsFifteenSecondsAndPassingPreservesTime() {
        var g=fixture(List.of(),List.of(),List.of(),BOMBCAT,BOMBCAT);
        g.apply(0,PartyGame.Move.draw());assertEquals(15000,g.view(0).bombMillis());
        g.advanceTime(5000);assertTrue(g.view(0).players().get(0).alive());
        assertEquals(10000,g.view(0).bombMillis());g.advanceTime(10000);assertEquals(1,g.explosions());
        var pass=fixture(List.of(PASS_BOMB),List.of(),List.of(),BOMBCAT,BOMBCAT);
        pass.apply(0,PartyGame.Move.draw());pass.advanceTime(2000);
        pass.apply(0,PartyGame.Move.play(PASS_BOMB));assertEquals(13000,pass.view(0).bombMillis());
    }
    @Test void onlyDrawingUnlocksEndTurnAndRequirementResetsForNextPlayer() {
        var g=fixture(List.of(PREDICT,STEAL,SWAP),List.of(KIT,REVERSE),List.of(),PREDICT,KIT,BOMBCAT,BOMBCAT);
        assertThrows(IllegalStateException.class,()->end(g,0));
        g.apply(0,PartyGame.Move.play(PREDICT));
        g.apply(0,new PartyGame.Move(STEAL,1),0);
        assertEquals(1,g.view(0).drawsLeft());
        assertThrows(IllegalStateException.class,()->end(g,0));
        g.apply(0,new PartyGame.Move(SWAP,1));
        assertThrows(IllegalStateException.class,()->end(g,0));
        g.apply(0,PartyGame.Move.draw());
        assertTrue(g.view(0).legalMoves().contains(PartyGame.Move.endTurn()));
        end(g,0);assertEquals(1,g.view(0).current());assertEquals(1,g.view(1).drawsLeft());
        assertThrows(IllegalStateException.class,()->end(g,1));
        g.apply(1,PartyGame.Move.draw());end(g,1);assertEquals(2,g.view(0).current());
    }
    @Test void cardsAndDrawsCanAlternateUntilThePlayerEnds() {
        var g=fixture(List.of(PREDICT,REVERSE,REVERSE),List.of(),List.of(),STEAL,SHUFFLE,PREDICT,BOMBCAT,BOMBCAT);
        assertFalse(g.view(0).legalMoves().contains(PartyGame.Move.endTurn()));
        g.apply(0,PartyGame.Move.play(PREDICT));g.apply(0,PartyGame.Move.draw());
        g.apply(0,PartyGame.Move.play(REVERSE));g.apply(0,PartyGame.Move.play(REVERSE));
        g.apply(0,PartyGame.Move.draw());g.apply(0,PartyGame.Move.play(SHUFFLE));
        assertEquals(6,g.view(0).actionsTaken());assertEquals(0,g.view(0).current());assertEquals(0,g.turns());
        assertEquals(1,g.view(0).direction());assertTrue(g.view(0).legalMoves().contains(PartyGame.Move.draw()));
        end(g,0);assertEquals(1,g.view(0).current());assertEquals(0,g.view(0).actionsTaken());
    }
    @Test void buryTopMovesOnlyTheTopCardIntoRandomInteriorWithoutRevealingIt() throws Exception {
        var indices=new HashSet<Integer>();
        for(int seed=0;seed<50;seed++) {
            var original=List.of(BOMBCAT,KIT,SHUFFLE,REVERSE,STEAL,PREDICT);
            var g=new PartyGame(List.of(List.of(PREDICT,REPOSITION),List.of(),List.of()),original);
            var random=PartyGame.class.getDeclaredField("random");random.setAccessible(true);((Random)random.get(g)).setSeed(seed*0x9E3779B97F4A7C15L);
            g.apply(0,PartyGame.Move.play(PREDICT));assertEquals(BOMBCAT,g.view(0).prediction());
            g.apply(0,PartyGame.Move.play(REPOSITION));
            var field=PartyGame.class.getDeclaredField("deck");field.setAccessible(true);
            var pile=new ArrayList<>((List<?>)field.get(g));int index=pile.indexOf(BOMBCAT);indices.add(index);
            assertTrue(index>0 && index<pile.size()-1);pile.remove(BOMBCAT);assertEquals(original.subList(1,original.size()),pile);
            assertEquals(original.size(),g.view(0).deckSize());assertEquals(1,g.view(0).bombsRemaining());
            assertNull(g.view(0).prediction());assertNull(g.revealedCard(0));assertNull(g.revealedCard(1));
            assertEquals(REPOSITION,g.event().card());assertEquals(-1,g.view(0).bombOwner());assertEquals(0,g.turns());
            g.apply(0,PartyGame.Move.draw());assertEquals(List.of(KIT),g.view(0).hand());
        }
        assertTrue(indices.size()>1,"Insertion must be random, not a fixed depth");
    }
    @Test void buryTopRejectsPilesWithoutAnInteriorBeforeSpendingTheCard() {
        for(int size=0;size<3;size++) {
            var g=new PartyGame(List.of(List.of(REPOSITION),List.of()),Collections.nCopies(size,BOMBCAT));
            var before=g.view(0);
            assertFalse(before.legalMoves().contains(PartyGame.Move.play(REPOSITION)));
            assertThrows(IllegalStateException.class,()->g.apply(0,PartyGame.Move.play(REPOSITION)));
            assertEquals(before,g.view(0));
        }
    }
    @Test void doubleTroubleRequiresTwoDrawsBeforeUnlimitedPlayResumes() {
        var g=fixture(List.of(DOUBLE_TROUBLE),List.of(PREDICT,KIT),List.of(),KIT,SHUFFLE,PREDICT,BOMBCAT,BOMBCAT);
        g.apply(0,PartyGame.Move.play(DOUBLE_TROUBLE));g.apply(0,PartyGame.Move.draw());end(g,0);
        assertEquals(0,g.view(1).drawSource());assertEquals(Set.of(PartyGame.Move.draw()),g.view(1).legalMoves());
        g.apply(1,PartyGame.Move.draw());assertEquals(1,g.view(1).drawsLeft());
        assertThrows(IllegalStateException.class,()->end(g,1));g.apply(1,PartyGame.Move.draw());
        assertEquals(1,g.view(1).current());assertTrue(g.view(1).legalMoves().contains(PartyGame.Move.play(PREDICT)));g.apply(1,PartyGame.Move.play(PREDICT));end(g,1);assertEquals(2,g.view(0).current());
    }
    @Test void kitOnFirstRequiredBombStillRequiresSecondDraw() {
        var g=fixture(List.of(DOUBLE_TROUBLE),List.of(KIT),List.of(),KIT,BOMBCAT,PREDICT,BOMBCAT);
        g.apply(0,PartyGame.Move.play(DOUBLE_TROUBLE));g.apply(0,PartyGame.Move.draw());end(g,0);g.apply(1,PartyGame.Move.draw());
        assertFalse(g.view(0).turnEndsAfterBomb());
        g.apply(1,PartyGame.Move.play(KIT));assertEquals(1,g.view(0).current());
        assertEquals(1,g.view(0).drawsLeft());assertEquals(0,g.view(0).drawSource());
        assertEquals(Set.of(PartyGame.Move.draw()),g.view(1).legalMoves());
        assertEquals(PartyGame.Move.draw(),BombCatAI.choosePartyAction(g.view(1),new Random(1)));
        assertThrows(IllegalStateException.class,()->end(g,1));
        g.apply(1,PartyGame.Move.draw());assertEquals(0,g.view(1).drawsLeft());
        end(g,1);assertEquals(2,g.view(0).current());
    }
    @Test void firstRequiredBombPreservesDrawAfterNineLivesButPassOrDeathEndsTurn() {
        for(var defense:List.of(NINE_LIVES,PASS_BOMB,PREDICT)) {
            var g=fixture(List.of(DOUBLE_TROUBLE),List.of(defense),List.of(KIT),KIT,BOMBCAT,PREDICT,BOMBCAT);
            g.apply(0,PartyGame.Move.play(DOUBLE_TROUBLE));g.apply(0,PartyGame.Move.draw());end(g,0);
            g.apply(1,PartyGame.Move.draw());
            if(defense==PASS_BOMB){g.apply(1,PartyGame.Move.play(PASS_BOMB));g.apply(2,PartyGame.Move.play(KIT));}
            else g.advanceTime(15000);
            if(defense==PREDICT){assertFalse(g.view(1).players().get(1).alive());assertEquals(2,g.view(0).current());}
            else if(defense==PASS_BOMB){assertEquals(2,g.view(0).current());assertTrue(g.view(1).legalMoves().isEmpty());assertEquals(1,g.view(2).drawsLeft());}
            else {assertEquals(1,g.view(0).current());assertEquals(Set.of(PartyGame.Move.draw()),g.view(1).legalMoves());}
        }
    }
    @Test void countdownKitAndPassingAreEmergencyResponsesNotExtraActions() {
        var g=fixture(List.of(PASS_BOMB),List.of(PASS_BOMB),List.of(KIT),BOMBCAT,BOMBCAT);
        g.apply(0,PartyGame.Move.draw());assertEquals(15000,g.view(0).bombMillis());
        assertFalse(g.view(0).legalMoves().contains(PartyGame.Move.endTurn()));
        g.apply(0,PartyGame.Move.play(PASS_BOMB));assertEquals(1,g.view(0).current());assertEquals(1,g.turns());
        g.apply(1,PartyGame.Move.play(PASS_BOMB));assertEquals(2,g.view(0).current());
        assertEquals(15000,g.view(0).bombMillis());g.apply(2,PartyGame.Move.play(KIT));
        assertEquals(2,g.view(0).current());
        assertEquals(2,g.turns());assertTrue(g.view(0).legalMoves().isEmpty());
        assertFalse(g.view(0).turnEndsAfterBomb());
    }
    @Test void unlimitedPassesCarryRemainingTimeAndRejectResponsesAfterZero() {
        var hand=Collections.nCopies(5,PASS_BOMB);
        var g=fixture(hand,hand,hand,BOMBCAT,BOMBCAT);
        g.apply(0,PartyGame.Move.draw());
        for(int i=0;i<9;i++) {
            int actor=i%3;
            g.advanceTime(100);
            long remaining=g.view(actor).bombMillis();
            g.apply(actor,PartyGame.Move.play(PASS_BOMB));
            assertEquals(remaining,g.view(0).bombMillis());
            assertEquals((actor+1)%3,g.view(0).bombOwner());
            assertEquals(i+1,g.view(0).passes());
            assertEquals(5-(i/3+1),g.view(actor).hand().size());
        }
        g.advanceTime(14099);assertEquals(1,g.view(0).bombMillis());
        g.apply(0,PartyGame.Move.play(PASS_BOMB));assertEquals(1,g.view(0).bombMillis());
        g.advanceTime(1);
        assertFalse(g.view(0).players().get(1).alive());assertEquals(2,g.view(0).current());
        assertThrows(IllegalStateException.class,()->g.apply(1,PartyGame.Move.play(PASS_BOMB)));
        assertEquals(1,g.explosions());
    }
    @Test void forcedDrawUsesCastersActionAndPreservesTargetsFutureAction() {
        var g=fixture(List.of(PICK_PLAYER),List.of(KIT),List.of(),BOMBCAT,PREDICT,BOMBCAT);
        g.apply(0,new PartyGame.Move(PICK_PLAYER,1));assertEquals(1,g.view(0).bombOwner());
        g.apply(1,PartyGame.Move.play(KIT));assertEquals(0,g.view(0).current());
        assertFalse(g.view(0).legalMoves().contains(PartyGame.Move.endTurn()));g.apply(0,PartyGame.Move.draw());end(g,0);
        assertEquals(1,g.view(1).current());
    }
    @Test void catnapEndsOwnTurnWithoutDrawingAndRespectsReverse() {
        var g=fixture(List.of(CATNAP),List.of(CATNAP,REVERSE),List.of(),PREDICT,BOMBCAT,BOMBCAT);
        int deck=g.view(0).deckSize();
        g.apply(0,PartyGame.Move.play(CATNAP));
        assertEquals(1,g.view(0).current());assertEquals(deck,g.view(0).deckSize());
        assertEquals(List.of(0),g.event().skipped());assertTrue(g.view(0).hand().isEmpty());
        assertTrue(g.view(0).legalMoves().isEmpty());assertEquals(1,g.turns());
        assertTrue(g.view(0).players().stream().noneMatch(p->p.statuses().contains(PartyGame.Status.CATNAP)));
        g.apply(1,PartyGame.Move.play(REVERSE));g.apply(1,PartyGame.Move.play(CATNAP));
        assertEquals(0,g.view(0).current());assertEquals(List.of(1),g.event().skipped());
        assertEquals(deck,g.view(0).deckSize());assertEquals(2,g.turns());
    }
    @Test void doubleTroubleDoesNotCarryAcrossRounds() {
        var g=fixture(List.of(DOUBLE_TROUBLE),List.of(),List.of(CATNAP),KIT,PREDICT,PREDICT,BOMBCAT,BOMBCAT);
        g.apply(0,PartyGame.Move.play(DOUBLE_TROUBLE));
        g.apply(0,PartyGame.Move.draw());end(g,0);assertEquals(2,g.view(1).drawsLeft());
        g.apply(1,PartyGame.Move.draw());g.apply(1,PartyGame.Move.draw());end(g,1);
        g.apply(2,PartyGame.Move.play(CATNAP));assertEquals(0,g.view(0).current());assertEquals(1,g.view(0).drawsTotal());
    }
    @Test void swapAndStealCanChainWithoutLeakingOtherHands() {
        var g=fixture(List.of(SWAP,KIT),List.of(STEAL,REVERSE),List.of(),PREDICT,BOMBCAT,BOMBCAT);
        g.apply(0,new PartyGame.Move(SWAP,1));assertEquals(List.of(STEAL,REVERSE),g.view(0).hand());assertEquals(List.of(KIT),g.view(1).hand());
        g.apply(0,new PartyGame.Move(STEAL,1));assertEquals(List.of(REVERSE,KIT),g.view(0).hand());
        var h=fixture(List.of(STEAL,KIT),List.of(PREDICT,SHUFFLE,REPOSITION),List.of(),BOMBCAT,BOMBCAT);
        var before=h.view(0);assertThrows(IllegalArgumentException.class,()->h.apply(0,new PartyGame.Move(STEAL,1),3));assertEquals(before,h.view(0));
        h.apply(0,new PartyGame.Move(STEAL,1),1);assertEquals(List.of(KIT,SHUFFLE),h.view(0).hand());
        assertEquals(List.of(PREDICT,REPOSITION),h.view(1).hand());assertEquals(SHUFFLE,h.revealedCard(0));assertNull(h.revealedCard(2));
        assertTrue(h.view(0).legalMoves().contains(PartyGame.Move.play(SHUFFLE)));
    }
    @Test void predictionRemainsPrivateAndNineLivesStillEndsTheBombRound() {
        var g=fixture(List.of(PREDICT,CATNAP),List.of(),List.of(),BOMBCAT,BOMBCAT);
        g.apply(0,PartyGame.Move.play(PREDICT));assertEquals(BOMBCAT,g.view(0).prediction());assertNull(g.view(1).prediction());assertEquals(0,g.view(0).current());assertThrows(IllegalStateException.class,()->end(g,0));g.apply(0,PartyGame.Move.play(CATNAP));assertNull(g.view(0).prediction());
        var h=fixture(List.of(NINE_LIVES),List.of(),List.of(),BOMBCAT,BOMBCAT);
        h.apply(0,PartyGame.Move.draw());h.advanceTime(15000);assertTrue(h.view(0).players().get(0).alive());assertEquals(1,h.view(0).current());assertTrue(h.view(0).legalMoves().isEmpty());
    }
    @Test void repeatedSafeDrawsAreUnlimitedButBombEndsRoundEvenWithKit() {
        var pile=new ArrayList<PartyCard>(Collections.nCopies(100,PREDICT));pile.add(BOMBCAT);pile.add(BOMBCAT);
        var g=new PartyGame(List.of(List.of(KIT,SHUFFLE),List.of(),List.of()),pile);
        double previousRisk=g.view(0).bombRisk();
        for(int i=0;i<100;i++) {
            g.apply(0,PartyGame.Move.draw());assertEquals(0,g.view(0).current());
            assertEquals(i+1,g.view(0).actionsTaken());
            assertEquals(0,g.view(0).drawsLeft());assertTrue(g.view(0).bombRisk()>previousRisk);
            previousRisk=g.view(0).bombRisk();
            assertTrue(g.view(0).legalMoves().containsAll(Set.of(PartyGame.Move.draw(),PartyGame.Move.endTurn())));
        }
        g.apply(0,PartyGame.Move.draw());assertTrue(g.view(0).turnEndsAfterBomb());
        assertEquals(Set.of(PartyGame.Move.play(KIT)),g.view(0).legalMoves());
        assertThrows(IllegalStateException.class,()->end(g,0));
        assertThrows(IllegalStateException.class,()->g.apply(0,PartyGame.Move.draw()));
        g.apply(0,PartyGame.Move.play(KIT));assertEquals(1,g.view(0).current());
        assertEquals(1,g.turns());assertTrue(g.view(0).players().get(0).alive());
    }
    @Test void passingCannotKeepTheOriginalRoundAlive() {
        var g=fixture(List.of(PASS_BOMB),List.of(),List.of(),BOMBCAT,BOMBCAT);
        g.apply(0,PartyGame.Move.draw());
        g.apply(0,PartyGame.Move.play(PASS_BOMB));g.advanceTime(15000);
        assertTrue(g.view(0).players().get(0).alive());assertFalse(g.view(0).players().get(1).alive());
        assertEquals(2,g.view(0).current());assertEquals(2,g.turns());
    }
    @Test void aiAlwaysEndsAfterRequiredDrawsEvenWhenBold() {
        var g=fixture(List.of(KIT),List.of(),List.of(),KIT,PREDICT,BOMBCAT,BOMBCAT);
        g.apply(0,PartyGame.Move.draw());
        var cautious=new Random(){@Override public double nextDouble(){return 0;}};
        var bold=new Random(){@Override public double nextDouble(){return .999;}};
        assertEquals(PartyGame.Move.endTurn(),BombCatAI.choosePartyAction(g.view(0),cautious));
        assertEquals(PartyGame.Move.endTurn(),BombCatAI.choosePartyAction(g.view(0),bold));
        var peek=fixture(List.of(PREDICT),List.of(),List.of(),KIT,BOMBCAT,BOMBCAT);
        peek.apply(0,PartyGame.Move.draw());
        peek.apply(0,PartyGame.Move.play(PREDICT));
        assertEquals(PartyGame.Move.endTurn(),BombCatAI.choosePartyAction(peek.view(0),bold));
    }
    @Test void detachedViewsAndPublicDrawEventsHideHands() {
        var g=fixture(List.of(),List.of(KIT),List.of(STEAL),PREDICT,BOMBCAT,BOMBCAT);
        var before=g.view(0);g.apply(0,PartyGame.Move.draw());assertTrue(before.hand().isEmpty());assertNull(g.event().card());
        assertFalse(g.event().message().contains("Predict"));assertThrows(UnsupportedOperationException.class,()->before.hand().add(KIT));
        assertThrows(UnsupportedOperationException.class,()->before.players().get(0).statuses().add(PartyGame.Status.BOMB));
    }
    @Test void seededPolicyAndEngineReplayExactly() {
        for(int n=2;n<=5;n++) {
            var a=new PartyGame(n,42);var b=new PartyGame(n,42);var ra=new Random(7);var rb=new Random(7);
            for(int step=0;step<1000 && !a.view(0).over();step++) {
                assertEquals(a.view(0),b.view(0));int actor=a.view(0).actor();
                var ma=BombCatAI.choosePartyAction(a.view(actor),ra);var mb=BombCatAI.choosePartyAction(b.view(actor),rb);assertEquals(ma,mb);
                if(ma!=null) {a.apply(actor,ma);b.apply(actor,mb);}
                a.advanceTime(900);b.advanceTime(900);
            }
            assertTrue(a.view(0).over());assertEquals(a.view(0),b.view(0));
        }
    }
    @Test void thousandsOfSeededMatchesFinish() throws Exception {
        var report=new StringBuilder("# Multiplayer balance run\n\n600 seeded AI matches per size; 2,400 total. Reaction time 900ms; no wall-clock sleeps.\n\n| Cats | Deck total | Mean turns | Min | P95 | Max | Mean moves | Passes/game | Seat wins |\n|---|---|---|---|---|---|---|---|---|\n");
        for(int n=2;n<=5;n++) {
            List<Integer> turns=new ArrayList<>(); int[] wins=new int[n]; long moves=0,passes=0;
            for(int seed=0;seed<600;seed++) {
                var g=new PartyGame(n,seed); var rng=new Random(seed+77); int steps=0;
                while(!g.view(0).over() && steps++<4000) {
                    var v=g.view(0); int actor=v.actor();
                    if(v.bombOwner()>=0) { g.advanceTime(900); v=g.view(0); if(v.over() || v.bombOwner()<0) continue; actor=v.actor(); }
                    var move=BombCatAI.choosePartyAction(g.view(actor),rng);
                    if(move!=null) { assertTrue(g.view(actor).players().get(actor).alive()); if(move.target()>=0) assertTrue(g.view(actor).players().get(move.target()).alive()); g.apply(actor,move); moves++; if(move.card()==PASS_BOMB) passes++; }
                }
                assertTrue(g.view(0).over(),"Unfinished seed "+seed+" / "+n); assertEquals(n-1,g.explosions());
                assertEquals(1,g.view(0).players().stream().filter(PartyGame.Seat::alive).count());
                wins[g.view(0).winner()]++; turns.add(g.turns());
            }
            Collections.sort(turns);
            report.append(String.format(Locale.ROOT,"| %d | %d | %.1f | %d | %d | %d | %.1f | %.2f | %s |%n",n,PartyDeck.configuration(n).values().stream().mapToInt(Integer::intValue).sum(),turns.stream().mapToInt(Integer::intValue).average().orElseThrow(),turns.get(0),turns.get(569),turns.get(599),moves/600.0,passes/600.0,Arrays.toString(wins)));
        }
        Files.createDirectories(Path.of("target/party-preview")); Files.writeString(Path.of("target/party-preview/balance.md"),report);
    }
}
