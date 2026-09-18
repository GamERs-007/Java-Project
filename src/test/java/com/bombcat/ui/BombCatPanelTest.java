package com.bombcat.ui;

import com.bombcat.engine.*;
import org.junit.jupiter.api.Test;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Supplier;
import static org.junit.jupiter.api.Assertions.*;

class BombCatPanelTest {
    @Test void entireSetupFlowAndCustomizationReachAllFourTables() throws Exception {
        edt(()->{
            var panel=new BombCatPanel();panel.setSize(1180,850);panel.setReducedMotion(true);layout(panel);
            try {
                assertEquals(List.of("PLAY","RULES","EXIT"),find(panel,ArcadeButton.class).stream().filter(BombCatPanelTest::visible).map(AbstractButton::getText).toList());
                assertTrue(find(panel,JComboBox.class).isEmpty());capture(panel,"menu");
                click(panel,"play");assertEquals("setup",panel.activePage());var setup=find(panel,SetupPanel.class).get(0);
                assertEquals(SetupPanel.Stage.MODE,setup.stage());capture(panel,"mode");
                click(panel,"solo");assertEquals(SetupPanel.Stage.CAT,setup.stage());assertEquals(2,setup.playerCount());
                var before=setup.look();capture(panel,"cat-before");
                click(panel,"randomOutfit");assertNotEquals(before,setup.look());
                before=setup.look();capture(panel,"cat-randomized");
                for(var part:CatLook.Part.values())click(panel,part.name()+"Next");
                assertNotEquals(before,setup.look());var customized=setup.look();capture(panel,"cat-customized");
                for(var part:CatLook.Part.values()){click(panel,part.name()+"Previous");assertEquals(before.label(part),setup.look().label(part));click(panel,part.name()+"Next");}
                assertEquals(customized,setup.look());click(panel,"ready");assertEquals("game",panel.activePage());layout(panel);
                var table=find(panel,PartyTable.class).get(0);assertEquals(2,table.observation().players().size());assertEquals(customized,table.observation().players().get(0).look());assertOpening(table);capture(panel,"solo");
                returnToMenu(table);assertFalse(table.running());
                click(panel,"play");click(panel,"partyMode");assertEquals(SetupPanel.Stage.COUNT,setup.stage());
                assertEquals(3,setup.playerCount());assertFalse(named(panel,"fewerPlayers").isEnabled());
                click(panel,"fewerPlayers");assertEquals(3,setup.playerCount());capture(panel,"count-3");
                click(panel,"morePlayers");assertEquals(4,setup.playerCount());capture(panel,"count-4");
                click(panel,"morePlayers");assertEquals(5,setup.playerCount());assertFalse(named(panel,"morePlayers").isEnabled());click(panel,"morePlayers");assertEquals(5,setup.playerCount());capture(panel,"count-5");
                click(panel,"fewerPlayers");assertEquals(4,setup.playerCount());
                for(int n=3;n<=5;n++) {
                    while(setup.playerCount()>n)click(panel,"fewerPlayers");while(setup.playerCount()<n)click(panel,"morePlayers");
                    click(panel,"continue");assertEquals(SetupPanel.Stage.CAT,setup.stage());assertEquals(customized,setup.look());click(panel,"ready");layout(panel);
                    assertEquals(n,table.observation().players().size());assertOpening(table);assertEquals(n,table.observation().players().stream().map(PartyGame.Seat::name).distinct().count());
                    assertEquals(n,table.observation().players().stream().map(PartyGame.Seat::look).distinct().count());capture(panel,"party-"+n);
                    panel.setSize(1100,820);layout(panel);capture(panel,"party-"+n+"-minimum");panel.setSize(1180,850);layout(panel);
                    returnToMenu(table);click(panel,"play");click(panel,"partyMode");
                }
                click(panel,"setupBack");assertEquals(SetupPanel.Stage.MODE,setup.stage());click(panel,"setupBack");assertEquals("menu",panel.activePage());
                return null;
            } finally {panel.shutdown();}
        });
    }
    @Test void rulesContainEveryCardAndAllSectionsWithActualArtwork() throws Exception {
        edt(()->{
            var panel=new BombCatPanel();panel.setSize(1180,850);panel.setReducedMotion(true);layout(panel);
            try {
                click(panel,"rules");assertEquals("rules",panel.activePage());var rules=find(panel,RulesPanel.class).get(0);
                for(var section:RulesPanel.Section.values()) {click(panel,section.name());assertEquals(section,rules.section());capture(panel,"rules-"+section.name().toLowerCase());}
                click(panel,"CARDS");assertFalse(named(panel,"previousCards").isEnabled());
                Set<PartyCard> shown=EnumSet.noneOf(PartyCard.class);int page=0;
                do {shown.addAll(rules.visibleCards());capture(panel,"gallery-"+page++);if(!named(panel,"nextCards").isEnabled())break;click(panel,"nextCards");}while(page<8);
                assertEquals(EnumSet.allOf(PartyCard.class),shown);assertFalse(named(panel,"nextCards").isEnabled());click(panel,"previousCards");assertTrue(named(panel,"nextCards").isEnabled());
                click(panel,"motion");assertFalse(rules.reduced);click(panel,"motion");assertTrue(rules.reduced);
                click(panel,"rulesMenu");assertEquals("menu",panel.activePage());return null;
            } finally {panel.shutdown();}
        });
    }
    @Test void actualTimerRemainsResponsiveAndNavigationStopsIt() throws Exception {
        var panel=edt(()->{var p=new BombCatPanel();p.setSize(1180,850);p.setReducedMotion(true);long safeSeed=0;
            while(true){var probe=new PartyGame(2,safeSeed);probe.apply(0,PartyGame.Move.draw());if(probe.view(0).bombOwner()<0)break;safeSeed++;}
            p.begin(safeSeed);layout(p);return p;});
        try {
            var table=edt(()->find(panel,PartyTable.class).get(0));
            assertTrue(edt(table::isOpaque),"The full-surface table must not repaint its ancestors every frame");
            edt(()->{table.dispatchEvent(new java.awt.event.MouseEvent(table,java.awt.event.MouseEvent.MOUSE_PRESSED,System.currentTimeMillis(),0,(int)(537*table.getWidth()/1180.0),(int)(260*table.getHeight()/760.0),1,false,java.awt.event.MouseEvent.BUTTON1));return null;});
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(8),started=System.nanoTime();
            edt(()->{assertTrue(table.running());return null;});assertTrue(System.nanoTime()-started<TimeUnit.SECONDS.toNanos(1));
            while(System.nanoTime()<deadline){if(edt(()->!table.busy()))break;Thread.sleep(20);}
            edt(()->{assertFalse(table.busy());assertEquals(0,table.observation().current());return null;});
            Thread.sleep(250);assertEquals(0,edt(()->table.observation().current()));
            edt(()->{table.dispatchEvent(new java.awt.event.MouseEvent(table,java.awt.event.MouseEvent.MOUSE_PRESSED,System.currentTimeMillis(),0,(int)(800*table.getWidth()/1180.0),(int)(518*table.getHeight()/760.0),1,false,java.awt.event.MouseEvent.BUTTON1));assertEquals(1,table.observation().current());return null;});
            deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(9);
            while(System.nanoTime()<deadline){if(edt(()->table.observation().revision()>3))break;Thread.sleep(20);}
            edt(()->{assertTrue(table.observation().revision()>3);returnToMenu(table);assertFalse(table.running());return null;});
            var stopped=edt(table::observation);Thread.sleep(80);assertEquals(stopped,edt(table::observation));
        } finally {edt(()->{panel.shutdown();return null;});}
    }
    private static void assertOpening(PartyTable table) {
        assertEquals(20.0,table.observation().bombRisk(),.000001);
        assertEquals(table.observation().players().size()*10,table.observation().deckSize());
        assertEquals(List.of(PartyCard.KIT,PartyCard.CATNAP),table.observation().hand());
        assertTrue(table.observation().players().stream().allMatch(p->p.cardCount()==2));
    }
    private static void returnToMenu(PartyTable table) {table.dispatchEvent(new java.awt.event.MouseEvent(table,java.awt.event.MouseEvent.MOUSE_PRESSED,System.currentTimeMillis(),0,(int)(1080*table.getWidth()/1180.0),(int)(30*table.getHeight()/760.0),1,false,java.awt.event.MouseEvent.BUTTON1));}
    private static void click(Container p,String name) {named(p,name).doClick(0);layout(p);}
    private static AbstractButton named(Container p,String name) {return find(p,AbstractButton.class).stream().filter(b->name.equals(b.getName())&&visible(b)).findFirst().orElseThrow(()->new AssertionError("Missing "+name));}
    private static boolean visible(Component c) {for(Component p=c;p!=null;p=p.getParent())if(!p.isVisible())return false;return true;}
    private static <T> List<T> find(Container p,Class<T> type) {var r=new ArrayList<T>();for(var c:p.getComponents()){if(type.isInstance(c))r.add(type.cast(c));if(c instanceof Container child)r.addAll(find(child,type));}return r;}
    private static void layout(Container p) {p.doLayout();for(var c:p.getComponents())if(c instanceof Container child)layout(child);}
    private static <T>T edt(Supplier<T> action)throws Exception {var task=new FutureTask<T>(action::get);SwingUtilities.invokeAndWait(task);return task.get();}
    private static void capture(JComponent panel,String name) {try {Files.createDirectories(Path.of("target/finished-preview"));var image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);var g=image.createGraphics();panel.paint(g);g.dispose();javax.imageio.ImageIO.write(image,"png",Path.of("target/finished-preview/"+name+".png").toFile());}catch(Exception e){throw new AssertionError(e);}}
}
