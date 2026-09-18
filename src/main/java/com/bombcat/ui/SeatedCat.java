package com.bombcat.ui;

import com.bombcat.engine.CatLook;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;

/** Shared 32 x 32 pixel master: upright ears, seated paws and an upturned tail. */
final class SeatedCat {
    static final Color OUT=new Color(23,17,35);
    private record Key(CatLook.Fur coat,Color tint,PixelArt.Mood mood,boolean blink) {}
    private static final LinkedHashMap<Key,BufferedImage> CACHE=new LinkedHashMap<>(64,.75f,true);
    static void paint(Graphics2D source,double x,double y,double width,double height,CatLook.Fur coat,Color tint,PixelArt.Mood mood,boolean blink) {
        var image=sprite(new Key(coat,tint,mood,blink));var g=(Graphics2D)source.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.translate(x,y);g.scale(width/32,height/32);g.drawImage(image,0,0,null);g.dispose();
    }
    private static synchronized BufferedImage sprite(Key key) {
        var image=CACHE.get(key);if(image!=null)return image;
        image=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);var g=image.createGraphics();
        Color fur=key.tint!=null?key.tint:switch(key.coat) {
            case WHITE,CALICO->new Color(242,245,240);case ORANGE->new Color(255,169,39);
            case GRAY->new Color(143,146,143);case BLACK->new Color(48,49,52);
            case SIAMESE->new Color(236,217,167);case CREAM->new Color(234,204,153);
        };
        Color shade=key.coat==CatLook.Fur.BLACK?new Color(36,37,42):new Color((int)(fur.getRed()*.76),(int)(fur.getGreen()*.76),(int)(fur.getBlue()*.79));
        Color pale=key.coat==CatLook.Fur.BLACK?new Color(57,59,60):key.coat==CatLook.Fur.ORANGE?new Color(255,193,61):new Color(252,247,223);
        Color stripe=key.coat==CatLook.Fur.ORANGE?new Color(198,98,22):new Color(87,89,94);
        Color brown=new Color(96,55,28),orange=new Color(244,157,32);
        // Tail silhouette sits behind the body and curls upward at the right.
        poly(g,OUT,20,25,26,25,26,19,28,17,31,17,31,26,29,26,29,29,25,31,19,31);
        poly(g,fur,22,27,28,27,28,19,30,19,30,25,28,25,28,28,24,29,22,29);
        r(g,28,20,2,3,key.coat==CatLook.Fur.SIAMESE?brown:shade);
        if(key.coat==CatLook.Fur.ORANGE||key.coat==CatLook.Fur.GRAY)r(g,28,23,2,2,stripe);
        if(key.coat==CatLook.Fur.CALICO){r(g,28,22,2,3,orange);r(g,24,27,3,2,shade);}
        poly(g,OUT,5,1,11,1,11,3,18,3,18,1,24,1,24,11,26,11,26,13,24,13,24,17,25,17,25,23,26,23,26,29,24,31,6,31,3,28,3,23,4,23,4,18,5,18,5,14,3,14,3,12,5,12);
        poly(g,fur,7,3,10,3,10,5,19,5,19,3,22,3,22,12,24,12,24,13,22,13,22,18,7,18,7,13,5,13,5,12,7,12);
        r(g,8,4,2,3,shade);r(g,19,4,2,3,shade);r(g,8,5,1,2,new Color(230,160,154));r(g,20,5,1,2,new Color(230,160,154));
        poly(g,fur,7,17,22,17,22,20,23,20,23,24,24,24,24,28,22,29,7,29,5,27,5,24,6,24,6,20,7,20);
        r(g,6,21,2,6,shade);r(g,21,21,2,7,shade);
        if(key.coat==CatLook.Fur.WHITE||key.coat==CatLook.Fur.GRAY||key.coat==CatLook.Fur.CALICO) {
            poly(g,new Color(250,250,240),11,16,18,16,18,19,20,19,20,24,18,24,18,28,10,28,10,24,8,24,8,20,11,20);
        } else {r(g,11,18,7,7,pale);r(g,10,20,9,4,pale);}
        if(key.coat==CatLook.Fur.ORANGE||key.coat==CatLook.Fur.GRAY) {
            r(g,11,5,2,3,stripe);r(g,15,5,2,2,stripe);r(g,19,5,2,3,stripe);
            r(g,7,9,2,2,stripe);r(g,20,14,2,2,stripe);r(g,7,20,3,2,stripe);r(g,20,24,3,2,stripe);
        }
        if(key.coat==CatLook.Fur.CALICO) {
            poly(g,orange,7,3,10,3,10,5,13,5,13,8,10,8,10,11,7,11);
            poly(g,stripe,18,5,22,5,22,12,19,12,19,9,17,9,17,7,18,7);
            r(g,20,18,2,5,orange);r(g,21,22,2,3,orange);r(g,7,26,3,3,orange);
        }
        if(key.coat==CatLook.Fur.SIAMESE) {
            poly(g,brown,8,6,21,6,21,15,19,15,19,17,10,17,10,15,8,15);
            r(g,7,3,3,4,brown);r(g,19,3,3,4,brown);r(g,7,25,4,4,brown);r(g,18,25,4,4,brown);
        }
        // Two front legs and four small toes make the seated silhouette readable.
        r(g,10,24,1,5,shade);r(g,18,24,1,5,shade);r(g,14,26,1,3,shade);
        r(g,8,28,1,1,OUT);r(g,12,28,1,1,OUT);r(g,17,28,1,1,OUT);r(g,21,28,1,1,OUT);
        Color eye=switch(key.coat){case BLACK->new Color(249,184,35);case ORANGE->new Color(72,132,69);case GRAY->new Color(87,168,146);default->new Color(65,182,216);};
        for(int ex:new int[]{10,18}) {
            if(key.mood==PixelArt.Mood.DEFEATED){r(g,ex,10,1,1,OUT);r(g,ex+2,10,1,1,OUT);r(g,ex+1,11,1,1,OUT);r(g,ex,12,1,1,OUT);r(g,ex+2,12,1,1,OUT);}
            else if(key.blink||key.mood==PixelArt.Mood.HAPPY||key.mood==PixelArt.Mood.RELIEVED||key.mood==PixelArt.Mood.CELEBRATING){r(g,ex,11,3,1,OUT);if(!key.blink)r(g,ex+1,10,1,1,OUT);}
            else {r(g,ex,10,2,key.mood==PixelArt.Mood.SHOCKED?4:3,eye);r(g,ex,10,1,1,pale);}
        }
        if(key.mood==PixelArt.Mood.ANGRY){r(g,9,9,2,1,OUT);r(g,11,10,2,1,OUT);r(g,18,10,2,1,OUT);r(g,20,9,2,1,OUT);}
        if(key.mood==PixelArt.Mood.WORRIED){r(g,10,8,2,1,OUT);r(g,18,8,2,1,OUT);r(g,23,14,1,3,UiStyle.BLUE);}
        r(g,14,14,2,1,new Color(232,126,147));
        if(key.mood==PixelArt.Mood.SHOCKED)r(g,14,16,2,2,OUT);
        if(key.mood==PixelArt.Mood.RELIEVED){r(g,8,14,2,1,UiStyle.CORAL);r(g,20,14,2,1,UiStyle.CORAL);}
        g.dispose();if(CACHE.size()>=128){var it=CACHE.entrySet().iterator();it.next();it.remove();}CACHE.put(key,image);return image;
    }
    private static void r(Graphics2D g,int x,int y,int w,int h,Color c){g.setColor(c);g.fillRect(x,y,w,h);}
    private static void poly(Graphics2D g,Color c,int... p){int n=p.length/2;int[] x=new int[n],y=new int[n];for(int i=0;i<n;i++){x[i]=p[i*2];y[i]=p[i*2+1];}g.setColor(c);g.fillPolygon(x,y,n);}
    private SeatedCat() {}
}
