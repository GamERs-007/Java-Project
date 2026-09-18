package com.bombcat.ui;

import com.bombcat.engine.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.BiConsumer;

final class SetupPanel extends GameScreen {
    enum Stage { MODE, COUNT, CAT }
    private Stage stage=Stage.MODE;
    private int players=3;
    private boolean solo;
    private CatLook look=CatLook.DEFAULT;
    private final Random wardrobeRandom=new Random();
    private long changedAt;
    private final List<ArcadeButton> modes=new ArrayList<>(), counts=new ArrayList<>(), cosmetics=new ArrayList<>();
    private final ArcadeButton minus,plus;
    SetupPanel(Runnable menu,BiConsumer<Integer,CatLook> start) {
        button("BACK","setupBack",24,680,148,43,()->{if(stage==Stage.MODE)menu.run();else if(stage==Stage.COUNT||solo)showMode();else show(Stage.COUNT);});
        modes.add(button("SOLO","solo",230,490,290,55,()->{solo=true;show(Stage.CAT);}));
        modes.add(button("PARTY","partyMode",660,490,290,55,()->{solo=false;show(Stage.COUNT);}));
        minus=button("-","fewerPlayers",397,520,90,60,()->changeCount(-1));counts.add(minus);
        plus=button("+","morePlayers",693,520,90,60,()->changeCount(1));counts.add(plus);
        counts.add(button("CONTINUE","continue",465,640,250,55,()->show(Stage.CAT)));
        for(var part:CatLook.Part.values()) {
            int y=381+part.ordinal()*51;
            cosmetics.add(button("<",part.name()+"Previous",315,y,60,39,()->{look=look.cycle(part,-1);changedAt=System.nanoTime();repaint();}));
            cosmetics.add(button(">",part.name()+"Next",805,y,60,39,()->{look=look.cycle(part,1);changedAt=System.nanoTime();repaint();}));
        }
        cosmetics.add(button("RANDOM OUTFIT","randomOutfit",785,270,220,46,this::randomizeLook));
        cosmetics.add(button("READY","ready",465,665,250,52,()->start.accept(solo?2:players,look)));
        show(Stage.MODE);
    }
    void showMode() {show(Stage.MODE);}
    Stage stage() {return stage;}
    int playerCount() {return solo?2:players;}
    CatLook look() {return look;}
    private void randomizeLook() {
        CatLook next;
        do {next=CatLook.random(wardrobeRandom);}while(next.equals(look));
        look=next;changedAt=System.nanoTime();repaint();
    }
    private void changeCount(int delta) {players=Math.max(3,Math.min(5,players+delta));changedAt=System.nanoTime();refresh();}
    private void show(Stage next) {stage=next;changedAt=System.nanoTime();refresh();}
    private void refresh() {modes.forEach(b->b.setVisible(stage==Stage.MODE));counts.forEach(b->b.setVisible(stage==Stage.COUNT));cosmetics.forEach(b->b.setVisible(stage==Stage.CAT));minus.setEnabled(players>3);plus.setEnabled(players<5);revalidate();repaint();}
    @Override protected void paintScene(Graphics2D g) {
        title(g,stage==Stage.MODE?"BOMB CAT / SELECT MODE":stage==Stage.COUNT?"BOMB CAT / FILL THE TABLE":"BOMB CAT / YOUR CAT");
        double age=(System.nanoTime()-changedAt)/1e9;
        int bounce=reduced?0:(int)(Math.sin(Math.min(1,age/.28)*Math.PI)*7);
        int bob=reduced?0:(int)(Math.sin(System.nanoTime()/480_000_000.0)*3);
        if(stage==Stage.MODE) {
            center(g,"HOW MUCH TROUBLE?",590,137,28,UiStyle.INK);
            modeCard(g,195,"A TABLE FOR TWO","You + one mischievous AI cat",false);
            modeCard(g,625,"BRING THE WHOLE CLUB","You + two to four AI cats",true);
            center(g,"Same fuse. Same chaos. Choose your company.",590,610,18,UiStyle.MUTED);
        } else if(stage==Stage.COUNT) {
            center(g,"PLAYERS",590,142,22,UiStyle.INK);
            center(g,Integer.toString(players),590,229-bounce,70+bounce,UiStyle.GOLD);
            g.setColor(UiStyle.FELT);g.fillOval(410,458,360,32);
            CatArt.paint(g,479,315+bob,8,look,PixelArt.Mood.HAPPY,false);
            center(g,"YOU + "+(players-1)+" AI CATS",590,614,18,UiStyle.MINT);
        } else {
            center(g,"YOUR CAT",590,111,26,UiStyle.INK);
            center(g,(solo?"SOLO · 2 CATS":"PARTY · "+players+" CATS"),590,141,14,UiStyle.MUTED);
            g.setColor(UiStyle.FELT);g.fillOval(405,339,370,25);
            CatArt.paint(g,492,215+bob,7,look,PixelArt.Mood.HAPPY,false);
            for(var part:CatLook.Part.values()) {
                int y=381+part.ordinal()*51;
                PixelArt.box(g,386,y,408,39,UiStyle.PANEL,UiStyle.LINE);
                text(g,part.name(),405,y+25,13,UiStyle.MUTED);
                center(g,look.label(part),663,y+25,16,UiStyle.INK);
            }
            center(g,"Style only. All cats have the same chances.",590,653,13,UiStyle.MUTED);
        }
    }
    private void modeCard(Graphics2D g,int x,String heading,String caption,boolean party) {
        PixelArt.box(g,x,183,360,395,UiStyle.PANEL,party?UiStyle.LILAC:UiStyle.MINT);
        g.setColor(UiStyle.FELT);g.fillOval(x+25,309,310,134);
        CatArt.paint(g,x+44,275,4,CatLook.DEFAULT,PixelArt.Mood.HAPPY,false);
        var wizard=new CatLook(CatLook.Fur.BLACK,CatLook.Hat.WIZARD,CatLook.Face.GLASSES,CatLook.Outfit.WIZARD_ROBE,CatLook.Accessory.NONE);
        CatArt.paint(g,x+209,275,4,wizard,PixelArt.Mood.THINKING,false);
        if(party)CatArt.paint(g,x+143,365,3,new CatLook(CatLook.Fur.WHITE,CatLook.Hat.CROWN,CatLook.Face.NONE,CatLook.Outfit.NONE,CatLook.Accessory.SCARF),PixelArt.Mood.HAPPY,false);
        CardView.back(g,x+155,296,51,73);
        center(g,heading,x+180,220,18,UiStyle.INK);
        center(g,party?"3–5 PLAYERS":"2 PLAYERS",x+180,462,19,UiStyle.GOLD);
        center(g,caption,x+180,560,13,UiStyle.MUTED);
    }
}
