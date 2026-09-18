package com.bombcat.engine;

import org.junit.jupiter.api.Test;
import java.util.*;
import static com.bombcat.engine.PartyCard.*;
import static org.junit.jupiter.api.Assertions.*;

class PartyPresentationStateTest {
    @Test void riskTracksDrawActiveBombPassReturnShuffleAndEmptyPile() {
        var game=new PartyGame(List.of(List.of(KIT,PASS_BOMB),List.of(KIT,SHUFFLE),List.of()),List.of(BOMBCAT,PREDICT,BOMBCAT));
        assertRisk(game,3,2,200.0/3);
        game.apply(0,PartyGame.Move.draw());assertRisk(game,2,1,50);
        game.apply(0,PartyGame.Move.play(PASS_BOMB));assertRisk(game,2,1,50);
        game.apply(1,PartyGame.Move.play(KIT));assertRisk(game,3,2,200.0/3);
        game.apply(1,PartyGame.Move.play(SHUFFLE));assertRisk(game,3,2,200.0/3);
        var safe=new PartyGame(List.of(List.of(),List.of()),List.of(PREDICT,BOMBCAT));
        safe.apply(0,PartyGame.Move.draw());assertRisk(safe,1,1,100);
        safe.apply(0,PartyGame.Move.endTurn());safe.apply(1,PartyGame.Move.draw());assertRisk(safe,0,0,0);
        safe.advanceTime(15000);assertRisk(safe,0,0,0);assertTrue(safe.view(0).over());
        var nine=new PartyGame(List.of(List.of(NINE_LIVES),List.of()),List.of(BOMBCAT));
        nine.apply(0,PartyGame.Move.draw());assertRisk(nine,0,0,0);
        nine.advanceTime(15000);assertRisk(nine,1,1,100);
    }
    private static void assertRisk(PartyGame g,int cards,int bombs,double risk) {
        for(int i=0;i<g.view(0).players().size();i++) {
            var v=g.view(i);assertEquals(cards,v.deckSize());assertEquals(bombs,v.bombsRemaining());assertEquals(risk,v.bombRisk(),.00001);
        }
    }
    @Test void cosmeticsAndNamesAreUniqueRepeatableAndIndependentOfRules() {
        for(int n=2;n<=5;n++)for(int seed=0;seed<100;seed++) {
            var human=CatLook.DEFAULT.cycle(CatLook.Part.HAT,3).cycle(CatLook.Part.FUR,2);
            var a=CatIdentity.cast(n,seed,human);assertEquals(a,CatIdentity.cast(n,seed,human));assertEquals(human,a.get(0).look());
            assertEquals(n,a.stream().map(CatIdentity::name).distinct().count());assertEquals(n,a.stream().map(CatIdentity::look).distinct().count());
            var plain=new PartyGame(n,seed);var dressed=new PartyGame(n,seed,a);
            var moves=new Random(seed+3);
            for(int step=0;step<1000&&!plain.view(0).over();step++) {
                var pv=plain.view(0);var dv=dressed.view(0);
                assertEquals(pv.current(),dv.current());assertEquals(pv.bombOwner(),dv.bombOwner());assertEquals(pv.bombMillis(),dv.bombMillis());assertEquals(pv.bombRisk(),dv.bombRisk());
                for(int i=0;i<n;i++){assertEquals(plain.view(i).hand(),dressed.view(i).hand());assertEquals(plain.view(i).legalMoves(),dressed.view(i).legalMoves());}
                int actor=pv.actor();var move=com.bombcat.ai.BombCatAI.choosePartyAction(plain.view(actor),moves);
                if(move!=null){plain.apply(actor,move);dressed.apply(actor,move);}plain.advanceTime(900);dressed.advanceTime(900);
            }
            assertTrue(plain.view(0).over());assertEquals(plain.view(0).winner(),dressed.view(0).winner());
        }
        assertNotEquals(CatIdentity.cast(5,0,CatLook.DEFAULT),CatIdentity.cast(5,1,CatLook.DEFAULT));
    }
    @Test void eachCosmeticCyclesAndCannotChangeOtherParts() {
        for(var part:CatLook.Part.values()) {
            var changed=CatLook.DEFAULT.cycle(part,1);assertNotEquals(CatLook.DEFAULT,changed);assertEquals(CatLook.DEFAULT,changed.cycle(part,-1));
            for(var other:CatLook.Part.values())if(other!=part)assertEquals(CatLook.DEFAULT.label(other),changed.label(other));
        }
    }
    @Test void soloUsesTimedRulesAndLeavesOutMeaninglessReverse() {
        assertEquals(24,PartyDeck.configuration(2).values().stream().mapToInt(Integer::intValue).sum());
        assertEquals(0,PartyDeck.configuration(2).get(REVERSE));
        var g=new PartyGame(List.of(List.of(PASS_BOMB),List.of(KIT)),List.of(BOMBCAT));
        g.apply(0,PartyGame.Move.draw());assertEquals(15000,g.view(0).bombMillis());g.apply(0,PartyGame.Move.play(PASS_BOMB));g.apply(1,PartyGame.Move.play(KIT));
        assertEquals(1,g.view(0).current());assertEquals(-1,g.view(0).bombOwner());
        g.apply(1,PartyGame.Move.draw());g.advanceTime(15000);assertTrue(g.view(0).over());assertEquals(0,g.view(0).winner());
    }
}
