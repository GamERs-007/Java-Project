package com.bombcat.ui;

import com.bombcat.engine.*;
import com.bombcat.ai.BombCatAI;
import org.junit.jupiter.api.Test;
import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import static com.bombcat.engine.PartyCard.*;
import static org.junit.jupiter.api.Assertions.*;

class PartyTableTest {
    @Test void defusedBombFliesBackUnderTheDrawPileForBothDefenses() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,false);
            try {
                for(var defense:List.of(KIT,NINE_LIVES)) {
                    var game=fixture(List.of(defense),List.of(),List.of(),BOMBCAT,PREDICT,BOMBCAT);
                    game.apply(0,PartyGame.Move.draw());install(t,game);
                    if(defense==KIT){t.beginAction(0,PartyGame.Move.play(KIT),-1);next(t);}else tick(t);
                    assertEquals(PartyTable.Phase.EFFECT,t.phase());
                    var resolved=game.view(0);assertEquals(3,resolved.deckSize());assertEquals(-1,resolved.bombOwner());
                    for(int ms:new int[]{850,1150,1500}) {
                        renderPhase(t,"bomb-return-"+defense+"-"+ms,ms);
                        assertEquals(resolved,game.view(0));
                    }
                    long start=(long)field(t,"phaseAt");
                    t.advancePresentation(start+1699_000_000L);assertEquals(PartyTable.Phase.EFFECT,t.phase());
                    finish(t);assertEquals(defense,field(t,"lastPlayed"));
                    game.apply(1,PartyGame.Move.draw());assertEquals(List.of(PREDICT),game.view(1).hand());
                }
            }finally{t.stop();}
        });
    }
    @Test void singleCardStealSkipsShuffleForHumanAndAi() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,false);
            try {
                var game=fixture(List.of(STEAL),List.of(KIT),List.of(),BOMBCAT,BOMBCAT);install(t,game);
                clickCard(t,STEAL);click(t,300,130);
                assertEquals(1,slots(t).size());set(t,"shuffleAt",System.nanoTime()-600_000_000L);
                capture(t,"steal-single-card");var slot=slots(t).get(0);click(t,slot.x+5,slot.y+5);
                assertEquals(PartyTable.Phase.ANNOUNCE,t.phase());finish(t);
                assertEquals(List.of(KIT),game.view(0).hand());assertTrue(game.view(1).hand().isEmpty());
                game=fixture(List.of(KIT),List.of(STEAL),List.of(),PREDICT,BOMBCAT,BOMBCAT);
                game.apply(0,PartyGame.Move.draw());game.apply(0,PartyGame.Move.play(PREDICT));game.apply(0,PartyGame.Move.endTurn());install(t,game);
                t.beginAction(1,new PartyGame.Move(STEAL,0),0);
                long start=(long)field(t,"phaseAt");t.advancePresentation(start+550_000_000L);
                assertEquals(PartyTable.Phase.EFFECT,t.phase());finish(t);
                assertEquals(List.of(KIT),game.view(1).hand());assertTrue(game.view(0).hand().isEmpty());
            }finally{t.stop();}
        });
    }
    @Test void spectatorSeesOnlyTargetedStealAndTransferredCardBack() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,false);
            try {
                var game=fixture(List.of(),List.of(STEAL),List.of(PREDICT,KIT),SHUFFLE,BOMBCAT,BOMBCAT);
                game.apply(0,PartyGame.Move.draw());game.apply(0,PartyGame.Move.endTurn());install(t,game);
                t.beginAction(1,new PartyGame.Move(STEAL,2),0);
                assertEquals(-1,field(t,"stealTarget"));assertNull(field(t,"selectedSlot"));
                renderPhase(t,"steal-spectator-target",260);next(t);
                assertNull(field(t,"revealed"));assertNull(game.revealedCard(0));
                renderPhase(t,"steal-spectator-transfer",450);finish(t);
                assertEquals(List.of(PREDICT),game.view(1).hand());assertEquals(List.of(KIT),game.view(2).hand());
            }finally{t.stop();}
        });
    }
    @Test void automaticNineLivesFliesToPlayedAndRemainsThereForHumanAndAi() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,false);
            try {
                for(int actor:new int[]{0,1}) {
                    var game=actor==0?fixture(List.of(NINE_LIVES),List.of(),List.of(),BOMBCAT,BOMBCAT)
                            :fixture(List.of(PICK_PLAYER),List.of(NINE_LIVES),List.of(),BOMBCAT,BOMBCAT);
                    game.apply(0,actor==0?PartyGame.Move.draw():new PartyGame.Move(PICK_PLAYER,1));install(t,game);
                    tick(t);assertEquals(PartyTable.Phase.EFFECT,t.phase());
                    assertEquals("NINE_LIVES",game.event().kind());assertFalse(game.view(actor).hand().contains(NINE_LIVES));
                    renderPhase(t,"nine-lives-flight-"+actor,300);finish(t);
                    assertEquals(NINE_LIVES,field(t,"lastPlayed"));assertEquals(-1,t.observation().bombOwner());
                    assertTrue(t.observation().players().get(actor).alive());capture(t,"nine-lives-played-"+actor);
                }
            }finally{t.stop();}
        });
    }
    @Test void explosionRendersFlashWaveAndSmokeWithoutChangingTheResolvedGame() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,false);
            try {
                for(boolean reduced:new boolean[]{false,true}) {
                    t.setReducedMotion(reduced);
                    var game=fixture(List.of(),List.of(),List.of(),BOMBCAT,BOMBCAT);
                    game.apply(0,PartyGame.Move.draw());install(t,game);
                    click(t,800,528);assertEquals(PartyTable.Phase.EFFECT,t.phase());
                    var resolved=game.view(0);
                    for(int ms:new int[]{80,240,550,950}) {
                        renderPhase(t,"explosion-"+(reduced?"reduced-":"")+ms,ms);
                        assertEquals(resolved,game.view(0));assertEquals(1,game.explosions());
                    }
                    finish(t);assertFalse(t.observation().players().get(0).alive());
                }
            }finally{t.stop();}
        });
    }
    @Test void noDefenseEndButtonExplodesAndAiEndsWithoutHumanInput() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,true);
            try {
                var game=fixture(List.of(),List.of(),List.of(),BOMBCAT,BOMBCAT);
                game.apply(0,PartyGame.Move.draw());install(t,game);
                click(t,800,528);assertEquals(PartyTable.Phase.EFFECT,t.phase());finish(t);
                assertFalse(t.observation().players().get(0).alive());assertEquals(1,game.explosions());
                game=fixture(List.of(PICK_PLAYER),List.of(),List.of(),BOMBCAT,BOMBCAT);
                game.apply(0,new PartyGame.Move(PICK_PLAYER,1));install(t,game);
                set(t,"aiAt",System.nanoTime()-1);tick(t);finish(t);
                assertFalse(t.observation().players().get(1).alive());assertEquals(1,game.explosions());
                assertEquals(0,t.observation().current());
            }finally{t.stop();}
        });
    }
    @Test void bombBorderShrinksOverFifteenSeconds() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,true);
            try {
                var game=fixture(List.of(PASS_BOMB),List.of(),List.of(),BOMBCAT,BOMBCAT);
                game.apply(0,PartyGame.Move.draw());install(t,game);
                assertEquals(15000,game.view(0).bombMillis());capture(t,"bomb-border-full");
                int red=new Color(255,65,75).getRGB();
                assertEquals(red,render(t).getRGB(550,370));
                game.advanceTime(7500);set(t,"view",game.view(0));capture(t,"bomb-border-half");
                var half=render(t);assertEquals(red,half.getRGB(550,370));assertNotEquals(red,half.getRGB(630,370));
                assertEquals(red,half.getRGB(550,511));assertNotEquals(red,half.getRGB(630,511));
                game.advanceTime(7499);set(t,"view",game.view(0));capture(t,"bomb-border-last-moment");
                assertEquals(1,game.view(0).bombMillis());assertTrue(game.view(0).players().get(0).alive());
                game.advanceTime(1);assertEquals(1,game.explosions());
            }finally{t.stop();}
        });
    }
    @Test void passPressAfterDeadlineCannotBeatADelayedTimerTick() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,false);
            try {
                var game=fixture(List.of(PASS_BOMB),List.of(),List.of(),BOMBCAT,BOMBCAT);
                game.apply(0,PartyGame.Move.draw());install(t,game);render(t);
                set(t,"lastTick",System.nanoTime()-15_100_000_000L);
                clickCard(t,PASS_BOMB);
                assertEquals(0,game.view(0).passes());assertEquals(1,game.explosions());
                assertFalse(game.view(0).players().get(0).alive());assertNull(field(t,"pending"));
            }finally{t.stop();}
        });
    }
    @Test void firstPressAcceptsNextActionDuringResultWithoutWaitingOrDoubleFiring() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1770,1140);t.start(3,42,false);
            try {
                var game=fixture(List.of(PREDICT),List.of(),List.of(),SHUFFLE,BOMBCAT,BOMBCAT);install(t,game);
                t.beginAction(0,PartyGame.Move.play(PREDICT),-1);next(t);next(t);
                assertEquals(PartyTable.Phase.RESULT,t.phase());
                t.dispatchEvent(new MouseEvent(t,MouseEvent.MOUSE_PRESSED,System.currentTimeMillis(),0,855,777,1,false,MouseEvent.BUTTON3));
                assertEquals(PartyTable.Phase.RESULT,t.phase());
                click(t,855,777);
                assertEquals(PartyTable.Phase.ANNOUNCE,t.phase());
                assertEquals(PartyGame.Move.draw(),field(t,"pending"));
                t.dispatchEvent(new MouseEvent(t,MouseEvent.MOUSE_RELEASED,System.currentTimeMillis(),0,856,778,1,false,MouseEvent.BUTTON1));
                t.dispatchEvent(new MouseEvent(t,MouseEvent.MOUSE_CLICKED,System.currentTimeMillis(),0,856,778,1,false,MouseEvent.BUTTON1));
                finish(t);assertEquals(2,game.view(0).deckSize());assertEquals(2,game.view(0).actionsTaken());
                assertEquals(List.of(SHUFFLE),game.view(0).hand());
            }finally{t.stop();}
        });
    }
    @Test void firstPressCanEndTurnDuringResultAndDefuseDuringTurnNotice() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,false);
            try {
                var game=fixture(List.of(PREDICT),List.of(),List.of(),SHUFFLE,BOMBCAT,BOMBCAT);install(t,game);
                t.beginAction(0,PartyGame.Move.play(PREDICT),-1);next(t);next(t);
                click(t,800,518);assertEquals(0,game.view(0).current());
                assertFalse(game.view(0).legalMoves().contains(PartyGame.Move.endTurn()));
                t.beginAction(0,PartyGame.Move.draw(),-1);next(t);next(t);
                click(t,800,518);assertEquals(1,game.view(0).current());
                game=fixture(List.of(KIT),List.of(),List.of(),BOMBCAT,SHUFFLE,BOMBCAT);install(t,game);
                t.beginAction(0,PartyGame.Move.draw(),-1);next(t);next(t);next(t);
                assertEquals(PartyTable.Phase.TURN,t.phase());
                clickCard(t,KIT);assertEquals(PartyTable.Phase.ANNOUNCE,t.phase());
                finish(t);assertEquals(-1,game.view(0).bombOwner());assertTrue(game.view(0).players().get(0).alive());
            }finally{t.stop();}
        });
    }
    @Test void realSwingTimerKeepsRequestingFramesWhileAPlayedCardIsInFlight() throws Exception {
        var table=new PartyTable[1];var previous=new RepaintManager[1];
        var frames=new java.util.concurrent.CountDownLatch(6);
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});table[0]=t;t.setSize(1180,760);t.start(3,42,false);
            install(t,fixture(List.of(REVERSE),List.of(),List.of(),BOMBCAT,BOMBCAT));
            t.beginAction(0,PartyGame.Move.play(REVERSE),-1);
            previous[0]=RepaintManager.currentManager(t);
            RepaintManager.setCurrentManager(new RepaintManager() {
                @Override public void addDirtyRegion(JComponent c,int x,int y,int w,int h) {
                    if(c==t && t.phase()==PartyTable.Phase.ANNOUNCE)frames.countDown();
                }
            });
        });
        try {
            assertTrue(frames.await(1,java.util.concurrent.TimeUnit.SECONDS),"Animation stopped requesting frames between phase boundaries");
            SwingUtilities.invokeAndWait(()->{
                assertEquals(PartyTable.Phase.ANNOUNCE,table[0].phase());

            });
        } finally {SwingUtilities.invokeAndWait(()->{table[0].stop();RepaintManager.setCurrentManager(previous[0]);});}
    }
    @Test void everyAnimationTickRequestsAFrameWithoutAdvancingTheRules() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,false);
            var original=RepaintManager.currentManager(t);
            var counter=new RepaintManager() {
                int frames;
                @Override public void addDirtyRegion(JComponent c,int x,int y,int w,int h) {
                    if(c==t)frames++;
                }
            };
            try {
                var game=fixture(List.of(REVERSE),List.of(),List.of(),KIT,BOMBCAT,BOMBCAT);game.apply(0,PartyGame.Move.draw());install(t,game);
                t.beginAction(0,PartyGame.Move.play(REVERSE),-1);
                RepaintManager.setCurrentManager(counter);
                for(var phase:List.of(PartyTable.Phase.ANNOUNCE,PartyTable.Phase.EFFECT,PartyTable.Phase.RESULT,PartyTable.Phase.TURN)) {
                    assertEquals(phase,t.phase());
                    long revision=game.view(0).revision();
                    for(int i=0;i<12;i++) {
                        set(t,"phaseAt",System.nanoTime()-i*16_000_000L);
                        int before=counter.frames;tick(t);
                        assertTrue(counter.frames>before,"No frame requested during "+phase);
                        assertEquals(phase,t.phase());assertEquals(revision,game.view(0).revision());
                    }
                    next(t);
                    if(phase==PartyTable.Phase.RESULT)t.beginAction(0,PartyGame.Move.endTurn(),-1);
                }
            } finally {RepaintManager.setCurrentManager(original);t.stop();}
        });
    }
    @Test void completeTwoThroughFiveCatMatchesThroughTheUiLoop() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var table=new PartyTable(()->{});table.setSize(1180,760);
            try {
                for(int n=2;n<=5;n++)for(int seed=0;seed<3;seed++) {
                    table.start(n,128+n+seed,seed%2==0);var choices=new Random(n+seed);int steps=0;
                    while(!table.observation().over() && steps++<3000) {
                        var v=table.observation();
                        if(v.actor()==0) {
                            var move=BombCatAI.choosePartyAction(v,choices);
                            if(move==null){expireBomb(table);continue;}
                            if(move.isEndTurn())click(table,800,518);
                            else if(move.isDraw())click(table,537,260);
                            else {
                                clickCard(table,move.card());
                                if(move.target()>=0) {
                                    var point=center(table,move.target());click(table,point.x,point.y);
                                    if(move.card()==STEAL){assertFalse(slots(table).isEmpty(),"Steal selection missing: "+n+" / "+seed+" step "+steps+" phase "+table.phase()+" targeting "+field(table,"targeting"));set(table,"shuffleAt",System.nanoTime()-1_600_000_000L);var slot=slots(table).get(0);click(table,slot.x+5,slot.y+5);}
                                }
                            }
                        } else {
                            set(table,"aiAt",0L);tick(table);
                            if(!table.busy() && v.bombOwner()>=0)expireBomb(table);
                        }
                        finish(table);
                    }
                    assertTrue(table.observation().over(),"UI stalled: "+n+" / "+seed);
                    assertEquals(1,table.observation().players().stream().filter(PartyGame.Seat::alive).count());
                    capture(table,"completed-"+n+"-cats-"+seed);assertTrue(table.recentActions().size()<=4);
                    click(table,460,574);assertFalse(table.observation().over());
                }
            } finally {table.stop();}
        });
    }
    @Test void alternatingDrawsAndCardPlaysStayInTheSameRound() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,false);
            try {
                var game=fixture(List.of(PREDICT,REVERSE),List.of(),List.of(),REVERSE,PREDICT,BOMBCAT,BOMBCAT);install(t,game);
                clickCard(t,PREDICT);finish(t);click(t,537,260);finish(t);
                clickCard(t,REVERSE);finish(t);clickCard(t,REVERSE);finish(t);
                assertEquals(0,t.observation().current());assertEquals(4,t.observation().actionsTaken());
                click(t,537,260);finish(t);clickCard(t,PREDICT);finish(t);
                assertEquals(6,t.observation().actionsTaken());capture(t,"unlimited-play-and-draw");
                click(t,800,518);assertEquals(1,t.observation().current());finish(t);
            }finally{t.stop();}
        });
    }
    @Test void directionIndicatorReversesWhenTheEffectCommitsAtEveryPartySize() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            for(int count=3;count<=5;count++) {
                var t=new PartyTable(()->{});t.setSize(1180,760);t.start(count,42,false);
                try {
                    var hands=new ArrayList<List<PartyCard>>();hands.add(List.of(REVERSE,REVERSE));
                    for(int i=1;i<count;i++)hands.add(List.of());
                    var ctor=PartyGame.class.getDeclaredConstructor(List.class,List.class);ctor.setAccessible(true);
                    install(t,ctor.newInstance(hands,List.of(PREDICT,BOMBCAT,BOMBCAT,BOMBCAT,BOMBCAT)));
                    assertEquals(1,t.shownDirection());capture(t,"direction-clockwise-"+count);
                    clickCard(t,REVERSE);assertEquals(1,t.shownDirection());next(t);
                    assertEquals(-1,t.shownDirection());capture(t,"direction-reversed-"+count);finish(t);
                    assertEquals(-1,t.shownDirection());clickCard(t,REVERSE);next(t);assertEquals(1,t.shownDirection());finish(t);
                    t.setReducedMotion(true);capture(t,"direction-reduced-"+count);
                }catch(Exception e){throw new AssertionError(e);}finally{t.stop();}
            }
            var motion=new TurnDirection();motion.advance(.2,1,true);assertTrue(motion.angle()>0);
            motion.advance(.2,-1,true);assertEquals(0,motion.angle(),.00001);
            motion.advance(.2,-1,true);assertTrue(motion.angle()<0);
            double angle=motion.angle();motion.advance(.2,1,false);assertEquals(angle,motion.angle());
        });
    }
    @Test void repeatDrawButtonStaysEnabledUntilBombAndDefusingHandsOffAutomatically() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,false);
            try {
                var game=fixture(List.of(KIT),List.of(),List.of(),PREDICT,SHUFFLE,BOMBCAT,BOMBCAT);install(t,game);
                for(int i=1;i<=2;i++) {
                    click(t,570,518);assertTrue(t.busy());finish(t);
                    assertEquals(0,t.observation().current());assertEquals(i,t.observation().actionsTaken());
                    assertTrue(t.observation().legalMoves().contains(PartyGame.Move.draw()));
                    assertTrue(t.observation().legalMoves().contains(PartyGame.Move.endTurn()));
                }
                capture(t,"push-your-luck-draw-again");
                click(t,570,518);finish(t);assertEquals(0,t.observation().bombOwner());
                click(t,800,518);click(t,570,518);assertFalse(t.busy());
                assertEquals(0,t.observation().current());capture(t,"push-your-luck-bomb");
                clickCard(t,KIT);finish(t);assertEquals(1,t.observation().current());
                assertEquals(1,game.turns());assertFalse(t.observation().turnEndsAfterBomb());
                assertTrue(t.observation().players().get(0).alive());capture(t,"push-your-luck-auto-end");
            }finally{t.stop();}
        });
    }
    @Test void buryTopKeepsTurnButCatnapAutomaticallyEndsIt() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,false);
            try {
                var game=fixture(List.of(REPOSITION,CATNAP,PREDICT),List.of(),List.of(),BOMBCAT,PREDICT,BOMBCAT);install(t,game);
                clickCard(t,REPOSITION);next(t);renderPhase(t,"bury-top-motion",600);finish(t);
                assertEquals(0,t.observation().current());
                clickCard(t,CATNAP);finish(t);
                assertEquals(1,t.observation().current());assertNull(t.observation().prediction());
                assertEquals(List.of(0),game.event().skipped());
                assertTrue(t.observation().hand().contains(PREDICT));
                capture(t,"skip-own-turn");
            }finally{t.stop();}
        });
    }
    @Test void humanAndAiStealRevealOnlyTheSelectedCardAndConsumeOneAction() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,false);
            try {
                var game=fixture(List.of(STEAL,KIT),List.of(PREDICT,SHUFFLE,REPOSITION),List.of(),BOMBCAT,BOMBCAT);install(t,game);
                clickCard(t,STEAL);click(t,300,130);assertEquals(3,slots(t).size());capture(t,"steal-hidden-choice");
                click(t,590,515);assertEquals(-1,field(t,"stealTarget"));
                clickCard(t,STEAL);click(t,300,130);var slot=slots(t).get(1);
                var order=(List<?>)field(t,"hiddenOrder");assertEquals(Set.of(0,1,2),new HashSet<>(order));assertNotEquals(List.of(0,1,2),order);
                PartyCard expected=game.view(1).hand().get((Integer)order.get(1));
                click(t,slot.x+5,slot.y+5);assertFalse(t.busy());assertEquals(List.of(STEAL,KIT),game.view(0).hand());
                set(t,"shuffleAt",System.nanoTime()-1000_000_000L);capture(t,"steal-shuffling");
                set(t,"shuffleAt",System.nanoTime()-1_600_000_000L);capture(t,"steal-ready");click(t,slot.x+5,slot.y+5);capture(t,"steal-selected");
                assertEquals(List.of(STEAL,KIT),game.view(0).hand());next(t);assertEquals(expected,field(t,"revealed"));
                renderPhase(t,"steal-reveal",1500);assertEquals(List.of(STEAL,KIT),t.observation().hand());finish(t);
                assertEquals(List.of(KIT,expected),t.observation().hand());assertEquals(0,t.observation().current());capture(t,"steal-result");
                game=fixture(List.of(PREDICT),List.of(STEAL),List.of(),SHUFFLE,BOMBCAT,BOMBCAT);game.apply(0,PartyGame.Move.draw());game.apply(0,PartyGame.Move.endTurn());install(t,game);
                t.beginAction(1,new PartyGame.Move(STEAL,0),0);next(t);renderPhase(t,"ai-steal-reveal",1500);finish(t);
                assertTrue(t.recentActions().stream().anyMatch(x->x.contains("STOLE YOUR PREDICT")));
            }finally{t.stop();}
        });
    }
    @Test void doubleTroubleAndForcedBombResolveBeforeEndIsAllowed() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,false);
            try {
                var game=fixture(List.of(DOUBLE_TROUBLE),List.of(),List.of(),KIT,PREDICT,SHUFFLE,BOMBCAT,BOMBCAT);install(t,game);
                clickCard(t,DOUBLE_TROUBLE);finish(t);click(t,570,518);finish(t);click(t,800,518);finish(t);
                for(int draw=1;draw<=2;draw++) {
                    assertEquals(draw,t.observation().drawsTotal()-t.observation().drawsLeft()+1);
                    t.beginAction(1,PartyGame.Move.draw(),-1);capture(t,"double-draw-"+draw);finish(t);
                }
                assertEquals(1,t.observation().current());assertTrue(game.view(1).legalMoves().containsAll(Set.of(PartyGame.Move.draw(),PartyGame.Move.endTurn())));
                game=fixture(List.of(PICK_PLAYER),List.of(PASS_BOMB),List.of(KIT),BOMBCAT,PREDICT,BOMBCAT);install(t,game);
                clickCard(t,PICK_PLAYER);click(t,300,130);finish(t);
                assertEquals(1,t.observation().actor());assertEquals(15000,game.view(0).bombMillis());
                t.beginAction(1,PartyGame.Move.play(PASS_BOMB),-1);finish(t);t.beginAction(2,PartyGame.Move.play(KIT),-1);finish(t);
                assertEquals(2,t.observation().current());assertTrue(game.view(0).legalMoves().isEmpty());
                t.beginAction(2,PartyGame.Move.draw(),-1);finish(t);
                t.beginAction(2,PartyGame.Move.endTurn(),-1);finish(t);assertEquals(0,t.observation().current());
            }finally{t.stop();}
        });
    }
    @Test void everyActionRendersOnTheTableAndFontsRemainConsolas() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,false);
            try {
                for(var card:List.of(PREDICT,CATNAP,SWAP,STEAL,REVERSE,DOUBLE_TROUBLE,SHUFFLE,PICK_PLAYER,REPOSITION)) {
                    var game=fixture(List.of(card,KIT),List.of(PREDICT),List.of(),SHUFFLE,BOMBCAT,BOMBCAT);install(t,game);
                    t.beginAction(0,new PartyGame.Move(card,card.targeted()?1:-1),card==STEAL?0:-1);
                    renderPhase(t,card.name().toLowerCase()+"-flight",220);next(t);
                    renderPhase(t,card.name().toLowerCase()+"-effect",650);next(t);
                    assertEquals(PartyTable.Phase.RESULT,t.phase());capture(t,card.name().toLowerCase()+"-result");finish(t);
                    assertEquals(card==CATNAP?1:0,t.observation().current());
                }
                UiStyle.installFonts();var panel=new BombCatPanel();try{checkFonts(panel);}finally{panel.shutdown();}
                assertEquals(UiStyle.FONT_FAMILY,UIManager.getFont("ToolTip.font").getFamily());
            }finally{t.stop();}
        });
    }
    @Test void hiddenHandsFitAndCardHoldCannotCollapseAfterLateTick() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var t=new PartyTable(()->{});t.setSize(1180,760);t.start(3,42,false);
            try {
                for(int size:new int[]{1,12,13,36,66}) {
                    var game=fixture(List.of(STEAL),Collections.nCopies(size,KIT),List.of(),BOMBCAT,BOMBCAT);install(t,game);
                    clickCard(t,STEAL);click(t,300,130);assertEquals(size,slots(t).size());
                    for(var r:slots(t))assertTrue(new Rectangle(82,242,1016,246).contains(r));click(t,590,515);
                }
                for(boolean reduced:new boolean[]{true,false}) {
                    t.setReducedMotion(reduced);var game=fixture(List.of(REVERSE),List.of(),List.of(),KIT,BOMBCAT,BOMBCAT);game.apply(0,PartyGame.Move.draw());install(t,game);
                    t.beginAction(0,PartyGame.Move.play(REVERSE),-1);long start=(long)field(t,"phaseAt");
                    t.advancePresentation(start+549_000_000L);assertEquals(PartyTable.Phase.ANNOUNCE,t.phase());
                    t.advancePresentation(start+10_000_000_000L);assertEquals(PartyTable.Phase.EFFECT,t.phase());
                    t.advancePresentation(start+10_000_000_000L);assertEquals(PartyTable.Phase.EFFECT,t.phase());finish(t);
                }
            }finally{t.stop();}
        });
    }
    private static void checkFonts(Component c) {
        if(c.getFont()!=null)assertEquals(UiStyle.FONT_FAMILY,c.getFont().getFamily(),c.getClass().getSimpleName());
        if(c instanceof Container parent)for(var child:parent.getComponents())checkFonts(child);
    }
    private static void expireBomb(PartyTable t){set(t,"lastTick",System.nanoTime()-16_000_000_000L);tick(t);finish(t);}
    private static void next(PartyTable t){t.advancePresentation(System.nanoTime()+10_000_000_000L);set(t,"phaseAt",System.nanoTime());set(t,"eventAt",System.nanoTime()-1_000_000_000L);}
    private static void finish(PartyTable t){for(int i=0;i<5&&t.busy();i++)next(t);assertFalse(t.busy());}
    private static void tick(PartyTable t){try{var m=PartyTable.class.getDeclaredMethod("tick");m.setAccessible(true);m.invoke(t);}catch(Exception e){throw new AssertionError(e);}}
    private static Point center(PartyTable t,int id){try{var m=PartyTable.class.getDeclaredMethod("center",int.class);m.setAccessible(true);return (Point)m.invoke(t,id);}catch(Exception e){throw new AssertionError(e);}}
    private static PartyGame fixture(List<PartyCard> a,List<PartyCard> b,List<PartyCard> c,PartyCard... deck) {
        try {var ctor=PartyGame.class.getDeclaredConstructor(List.class,List.class);ctor.setAccessible(true);return ctor.newInstance(List.of(a,b,c),List.of(deck));}catch(Exception e){throw new AssertionError(e);}
    }
    private static void install(PartyTable t,PartyGame game) {
        set(t,"game",game);set(t,"view",game.view(0));set(t,"event",game.event());set(t,"phase",PartyTable.Phase.IDLE);set(t,"pending",null);set(t,"targeting",null);set(t,"stealTarget",-1);set(t,"selectedSlot",null);set(t,"lastTick",System.nanoTime());
        capture(t,"fixture");
    }
    private static Object field(Object o,String name){try{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}catch(Exception e){throw new AssertionError(e);}}
    private static void set(Object o,String name,Object v){try{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,v);}catch(Exception e){throw new AssertionError(e);}}
    @SuppressWarnings("unchecked") private static List<Rectangle> slots(PartyTable t){return (List<Rectangle>)field(t,"hiddenSlots");}
    @SuppressWarnings("unchecked") private static void clickCard(PartyTable t,PartyCard card){render(t);var r=((Map<PartyCard,Rectangle>)field(t,"cards")).get(card);assertNotNull(r);click(t,r.x+5,r.y+5);}
    private static void click(PartyTable t,int x,int y){t.dispatchEvent(new MouseEvent(t,MouseEvent.MOUSE_PRESSED,System.currentTimeMillis(),0,x,y,1,false,java.awt.event.MouseEvent.BUTTON1));}
    private static void renderPhase(PartyTable t,String name,int millis){set(t,"phaseAt",System.nanoTime()-millis*1_000_000L);capture(t,name);}
    private static BufferedImage render(JComponent t){var image=new BufferedImage(t.getWidth(),t.getHeight(),BufferedImage.TYPE_INT_RGB);var g=image.createGraphics();t.paint(g);g.dispose();return image;}
    private static void capture(JComponent t,String name){try{Files.createDirectories(Path.of("target/simple-turn-preview"));javax.imageio.ImageIO.write(render(t),"png",Path.of("target/simple-turn-preview/"+name+".png").toFile());}catch(Exception e){throw new AssertionError(e);}}
}
