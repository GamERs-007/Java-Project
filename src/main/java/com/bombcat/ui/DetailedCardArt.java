package com.bombcat.ui;

import com.bombcat.engine.PartyCard;
import com.bombcat.engine.CardType;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;

/** Detailed master illustrations sampled onto a clean 80px pixel grid. */
final class DetailedCardArt {
    static final int SIZE=80;
    private static final Color OUT=new Color(45,35,53), FUR=new Color(245,210,151), SHADE=new Color(206,154,100),
            LIGHT=new Color(255,239,202), PINK=new Color(240,139,140), WHITE=new Color(255,246,220),
            TEAL=new Color(92,181,160), BLUE=new Color(77,123,164), PURPLE=new Color(104,77,149);

    private enum Illustration { BOMBCAT,KIT,PREDICT,NINE_LIVES,DOUBLE_TROUBLE,SHUFFLE,REPOSITION,REVERSE,STEAL,CATNAP,SWAP,PICK_PLAYER,PASS_BOMB }
    private static final Map<Illustration,BufferedImage> CACHE=new EnumMap<>(Illustration.class);
    static void paint(Graphics2D source,PartyCard card,int x,int y,int extent) {
        paint(source,Illustration.valueOf(card.name()),x,y,extent);
    }
    static void paint(Graphics2D source,CardType card,int x,int y,int extent) {
        paint(source,card==CardType.SKIP?Illustration.CATNAP:Illustration.valueOf(card.name()),x,y,extent);
    }
    private static void paint(Graphics2D source,Illustration card,int x,int y,int extent) {
        var image=CACHE.computeIfAbsent(card,DetailedCardArt::render);
        var g=(Graphics2D)source.create();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(image,x,y,extent,extent,null);g.dispose();
    }
    private static BufferedImage render(Illustration card) {
        var master=new BufferedImage(160,160,BufferedImage.TYPE_INT_ARGB);var g=master.createGraphics();g.scale(4,4);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        switch(card) {
            case DOUBLE_TROUBLE -> drawTwo(g);case SHUFFLE -> shuffle(g);case REPOSITION -> buryTop(g);case REVERSE -> reverse(g);
            case STEAL -> thief(g);case CATNAP -> nap(g);case SWAP -> swap(g);case PICK_PLAYER -> pick(g);
            case PASS_BOMB -> passBomb(g);
            case BOMBCAT -> bombCat(g);case KIT -> kit(g);case PREDICT -> predict(g);
            case NINE_LIVES -> nineLives(g);
        }
        g.dispose();var result=new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_ARGB);
        // Sample the master without smoothing, preserving the shared cats' coat palettes.
        for(int y=0;y<SIZE;y++)for(int x=0;x<SIZE;x++) {
            int rgb=master.getRGB(x*2+1,y*2+1);
            if((rgb>>>24)>=128)result.setRGB(x,y,rgb|0xff000000);
        }
        return result;
    }
    private static void bombCat(Graphics2D g) {
        var bomb=(Graphics2D)g.create();bomb.translate(-8,1);bomb.scale(1.4,1.4);litBomb(bomb);bomb.dispose();
        path(g,UiStyle.GOLD,1.5,3,11,5,13);
        path(g,UiStyle.GOLD,1.5,34,8,32,10);
        rect(g,35,15,2,2,WHITE);
    }
    private static void kit(Graphics2D g) {
        // Leather handle, metal clasps, inset lid and stitched corners.
        fill(g,new RoundRectangle2D.Double(12,4,16,10,4,4),OUT);
        fill(g,new RoundRectangle2D.Double(15,6,10,7,2,2),SHADE);
        rect(g,16,8,8,5,TEAL);
        fill(g,new RoundRectangle2D.Double(3,11,34,26,5,5),OUT);
        fill(g,new RoundRectangle2D.Double(5,13,30,22,3,3),BLUE);
        fill(g,new RoundRectangle2D.Double(5,13,28,18,3,3),TEAL);
        path(g,LIGHT,1.2,7,18,7,15,12,15);
        path(g,LIGHT,1.2,28,15,32,15,32,18);
        path(g,OUT,1,5,21,35,21);
        rect(g,9,19,3,5,OUT);rect(g,10,19,2,3,UiStyle.GOLD);
        rect(g,28,19,3,5,OUT);rect(g,28,19,2,3,UiStyle.GOLD);
        fill(g,new Ellipse2D.Double(12,18,16,16),OUT);
        fill(g,new Ellipse2D.Double(13,19,14,14),WHITE);
        rect(g,18,21,4,10,PINK);rect(g,15,24,10,4,PINK);
        rect(g,7,33,3,1,LIGHT);rect(g,30,33,3,1,LIGHT);
        sparkle(g,34,5,3,UiStyle.GOLD);
    }
    private static void predict(Graphics2D g) {
        // A glass oracle orb with a cat-pupil eye and a carved brass stand.
        fill(g,new Ellipse2D.Double(5,5,30,29),OUT);
        fill(g,new Ellipse2D.Double(7,7,26,25),PURPLE);
        fill(g,new Ellipse2D.Double(8,7,23,20),UiStyle.LILAC);
        fill(g,new Ellipse2D.Double(11,10,19,18),PURPLE);
        var eye=new Path2D.Double();eye.moveTo(10,19);eye.quadTo(20,9,30,19);eye.quadTo(20,29,10,19);eye.closePath();
        fill(g,eye,OUT);
        var inner=new Path2D.Double();inner.moveTo(12,19);inner.quadTo(20,12,28,19);inner.quadTo(20,25,12,19);inner.closePath();
        fill(g,inner,WHITE);
        fill(g,new Ellipse2D.Double(17,14,7,10),TEAL);
        poly(g,OUT,20,14,22,19,20,24,19,19);
        rect(g,18,16,2,2,LIGHT);
        path(g,WHITE,1.6,10,13,12,10,16,9);
        path(g,UiStyle.LILAC,1.4,29,24,26,28);
        poly(g,OUT,10,30,30,30,28,34,33,36,33,38,7,38,7,36,12,34);
        path(g,UiStyle.GOLD,2,12,31,16,33,24,33,28,31);
        rect(g,11,36,18,1,SHADE);rect(g,18,34,4,2,UiStyle.GOLD);
        sparkle(g,4,5,3,UiStyle.GOLD);sparkle(g,35,11,3,WHITE);
    }
    private static void nineLives(Graphics2D g) {
        // Nine distinct hearts surround a restored cat, with a light halo above it.
        for(int x:new int[]{1,17,33})heart(g,x,1);
        for(int y:new int[]{12,22,32}){heart(g,1,y);heart(g,33,y);}
        fill(g,new Ellipse2D.Double(13,8,15,5),OUT);
        fill(g,new Ellipse2D.Double(14,8,13,4),UiStyle.GOLD);
        fill(g,new Ellipse2D.Double(17,9,7,2),TEAL);
        cat(g,8,12,24,26,false);
    }
    private static void heart(Graphics2D g,double x,double y) {
        poly(g,OUT,x,y+1,x+1,y,x+3,y+1,x+5,y,x+6,y+1,x+6,y+3,x+3,y+6,x,y+3);
        poly(g,PINK,x+1,y+1,x+3,y+2,x+5,y+1,x+5,y+3,x+3,y+5,x+1,y+3);
        rect(g,x+1,y+1,1,1,LIGHT);
    }
    private static void sparkle(Graphics2D g,double x,double y,double radius,Color color) {
        poly(g,color,x,y-radius,x+1,y-1,x+radius,y,x+1,y+1,x,y+radius,x-1,y+1,x-radius,y,x-1,y-1);
    }
    private static void drawTwo(Graphics2D g) {
        var a=(Graphics2D)g.create();a.rotate(-.15,13,17);card(a,4,3,17,26,PURPLE);a.dispose();
        var b=(Graphics2D)g.create();b.rotate(.12,25,20);card(b,17,8,17,24,TEAL);b.dispose();
        g.setFont(UiStyle.font(9,true));g.setColor(WHITE);g.drawString("+2",28,39);
    }
    private static void card(Graphics2D g,double x,double y,double w,double h,Color c) {
        fill(g,new RoundRectangle2D.Double(x,y,w,h,3,3),OUT);
        fill(g,new RoundRectangle2D.Double(x+1.3,y+1.3,w-2.6,h-2.6,2,2),WHITE);
        fill(g,new Rectangle2D.Double(x+3,y+3,w-6,h-6),c);
        SeatedCat.paint(g,x+3,y+4,w-6,h-8,com.bombcat.engine.CatLook.Fur.WHITE,null,PixelArt.Mood.CALM,false);
    }
    private static void shuffle(Graphics2D g) {
        fill(g,new RoundRectangle2D.Double(5,2,30,36,4,4),OUT);
        fill(g,new RoundRectangle2D.Double(6.5,3.5,27,33,3,3),WHITE);
        rect(g,9,6,22,28,PURPLE);
        // Straight horizontal starts and ends, separated full triangular heads.
        path(g,WHITE,2.5,11,26,15,26,25,13,28,13);
        path(g,WHITE,2.5,11,13,15,13,25,26,28,26);
        poly(g,WHITE,26,8.5,32,13,26,17.5);
        poly(g,WHITE,26,21.5,32,26,26,30.5);
    }
    private static void buryTop(Graphics2D g) {
        // A lifted face-down card and a clear curved arrow into the split stack.
        card(g,4,24,23,14,BLUE);card(g,4,21,23,14,PURPLE);
        path(g,WHITE,1,6,31,25,31);path(g,WHITE,1,6,34,25,34);
        rect(g,3,25,25,3,OUT);
        card(g,4,17,23,7,TEAL);
        card(g,5,1,16,17,PURPLE);
        path(g,OUT,5,24,7,32,7,35,11,35,23,30,27);
        path(g,UiStyle.GOLD,2.5,24,7,32,7,35,11,35,23,30,27);
        poly(g,OUT,25,26,33,23,32,31);
        poly(g,UiStyle.GOLD,27,26,32,25,31,29);
    }
    private static void reverse(Graphics2D g) {
        // Preserve the approved arrow silhouettes on the original 20px grid.
        var arrows=(Graphics2D)g.create();arrows.scale(2,2);arrows.setColor(UiStyle.SHADOW);
        arrows.fillRect(4,1,10,2);arrows.fillRect(12,0,1,5);arrows.fillRect(13,1,1,3);arrows.fillRect(14,2,1,1);
        arrows.fillRect(1,4,2,5);arrows.fillRect(2,3,2,2);
        arrows.fillRect(6,16,10,2);arrows.fillRect(6,15,1,5);arrows.fillRect(5,16,1,3);arrows.fillRect(4,17,1,1);
        arrows.fillRect(17,11,2,5);arrows.fillRect(16,15,2,2);arrows.dispose();
        var body=(Graphics2D)g.create();body.rotate(-.12,20,21);cat(body,9,9,23,22,true);body.dispose();
    }
    /** The same upright, curled-tail cat used by every player portrait. */
    private static void cat(Graphics2D source,double x,double y,double width,double height,boolean lookingBack) {
        SeatedCat.paint(source,x,y,width,height,
                lookingBack?com.bombcat.engine.CatLook.Fur.CALICO:com.bombcat.engine.CatLook.Fur.ORANGE,
                null,PixelArt.Mood.CALM,false);
    }
    private static void thief(Graphics2D g) {
        cat(g,3,5,33,31,true);
        rect(g,11,14,15,4,OUT);rect(g,13,15,2,2,TEAL);rect(g,21,15,2,2,TEAL);
        rect(g,10,22,15,2,PINK);rect(g,23,24,3,6,PINK);
    }
    private static void nap(Graphics2D g) {
        fill(g,new Ellipse2D.Double(2,29,36,9),OUT);
        fill(g,new Ellipse2D.Double(3,29,34,7),PINK);
        SeatedCat.paint(g,5,7,29,29,com.bombcat.engine.CatLook.Fur.GRAY,null,PixelArt.Mood.CALM,true);
        g.setFont(UiStyle.font(7,true));g.setColor(WHITE);g.drawString("Zzz",25,7);
    }
    private static void swap(Graphics2D g) {
        path(g,WHITE,2,7,5,29,5);poly(g,WHITE,28,1,34,5,28,9);
        // Three offset cards in each hand; no part extends past the icon grid.
        for(int i=0;i<3;i++) {
            card(g,1+i*2,12+i*2,12,15,PURPLE);
            card(g,23+i*2,12+i*2,12,15,TEAL);
        }
        path(g,WHITE,2,32,35,11,35);poly(g,WHITE,12,31,6,35,12,39);
    }
    private static void passBomb(Graphics2D g) {
        SeatedCat.paint(g,0,21,18,18,com.bombcat.engine.CatLook.Fur.ORANGE,null,PixelArt.Mood.CALM,false);
        SeatedCat.paint(g,23,22,17,17,com.bombcat.engine.CatLook.Fur.WHITE,null,PixelArt.Mood.SHOCKED,false);
        // Short pixel paws reach toward the flying bomb.
        rect(g,11,27,7,4,OUT);rect(g,11,28,5,2,UiStyle.GOLD);
        rect(g,22,28,6,4,OUT);rect(g,23,29,5,2,WHITE);
        path(g,BLUE,1.5,38,24,38,26);
        // Broken flight marks leave the face and fuse clear.
        path(g,WHITE,1.3,5,17,8,14);
        path(g,WHITE,1.3,8,20,11,17);
        path(g,WHITE,1.4,31,12,34,15,35,19);
        poly(g,WHITE,31.5,18,35.5,22,38,17);
        litBomb(g);
    }
    private static void litBomb(Graphics2D g) {
        // The bomb shares the seated cat silhouette, with dark iron fur and a fuse.
        SeatedCat.paint(g,10,8,20,18,com.bombcat.engine.CatLook.Fur.BLACK,null,PixelArt.Mood.ANGRY,false);
        path(g,OUT,3,23,10,25,6,23,4);
        path(g,UiStyle.GOLD,1.5,23,10,25,6,23,4);
        poly(g,UiStyle.GOLD,22,0,23,2.5,26,2,24,4,25,6,22,5,20,6,20.5,3.5,18,2,21,2);
        rect(g,21,2,2,2,WHITE);
        path(g,LIGHT,1,14,14,14,12,16,12);
    }
    private static void pick(Graphics2D g) {
        cat(g,8,17,25,23,false);
        // Asymmetric hand silhouette: thumb at left, three curled fingers at right,
        // and a long, rounded index finger pointing down at the cat.
        var hand=new Path2D.Double();
        hand.moveTo(19,3);hand.lineTo(28,3);hand.lineTo(31,6);
        hand.quadTo(33,8,31,10);hand.lineTo(30,12);
        hand.quadTo(28,14,26,12);hand.quadTo(24,13,23,11);
        hand.lineTo(23,16);hand.quadTo(23,19,20.5,19);
        hand.quadTo(18,19,18,16);hand.lineTo(18,10);
        hand.quadTo(15,12,13.5,9);hand.quadTo(12,7,15,5);
        hand.lineTo(18,5);hand.closePath();
        fill(g,hand,FUR);g.setColor(OUT);g.setStroke(new BasicStroke(1.2f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(hand);
        // Thumb folds across the palm rather than forming a horizontal bar.
        path(g,SHADE,1.2,15,7,17,7,19,9,18,10);
        path(g,OUT,1,23,7,23,10,25,11);
        path(g,OUT,1,26,6.5,26,10,28,11);
        path(g,OUT,1,29,7,29,9.5,30,10);
        path(g,LIGHT,1,20,10,20,14);
        fill(g,new RoundRectangle2D.Double(19.5,15,2,2.5,1,1),LIGHT);
        path(g,SHADE,.8,19.5,12,21.5,12);
        // Narrow sleeve cuff keeps the wrist recognisable without dominating the hand.
        poly(g,OUT,18,0,29,0,29,4,18,4);
        rect(g,19,1,9,2,TEAL);rect(g,20,1,2,1,WHITE);
    }
    private static void path(Graphics2D g,Color color,double stroke,double... xy) {
        var p=new Path2D.Double();p.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)p.lineTo(xy[i],xy[i+1]);
        g.setColor(color);g.setStroke(new BasicStroke((float)stroke,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(p);
    }
    private static void poly(Graphics2D g,Color color,double... xy) {var p=new Path2D.Double();p.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)p.lineTo(xy[i],xy[i+1]);p.closePath();fill(g,p,color);}
    private static void fill(Graphics2D g,Shape s,Color color){g.setColor(color);g.fill(s);}
    private static void rect(Graphics2D g,double x,double y,double w,double h,Color c){fill(g,new Rectangle2D.Double(x,y,w,h),c);}
}
