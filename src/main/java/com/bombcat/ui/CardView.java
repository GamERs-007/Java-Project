package com.bombcat.ui;

import com.bombcat.engine.CardType;
import com.bombcat.engine.PartyCard;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;

/** Shared original artwork for the hand, deck, reveals and title scene. */
final class CardView {
    static final Rectangle ART_BOX = new Rectangle(10, 29, 90, 95);
    static final int ICON_X = 15, ICON_Y = 37, ICON_PIXEL = 4;
    // Cache complete faces (including text and shadow), not just the illustration.
    // Device scale keeps text crisp on HiDPI screens; LRU limits resize/gallery memory to 16 MiB.
    private record SpriteKey(Object card,int width,int height,int scale,boolean available) {}
    private static final LinkedHashMap<SpriteKey,BufferedImage> SPRITES=new LinkedHashMap<>(64,.75f,true);
    private static final long MAX_PIXELS=4L*1024*1024;
    private static long cachedPixels;
    private CardView() {}
    static void paint(Graphics2D source, PartyCard type, int x, int y, int width, int height, boolean available) {
        paintCached(source,type,x,y,width,height,available);
    }
    static void paint(Graphics2D source, CardType type, int x, int y, int width, int height, boolean available) {
        paintCached(source,type,x,y,width,height,available);
    }
    private static void paintCached(Graphics2D source,Object card,int x,int y,int width,int height,boolean available) {
        if(width<=0 || height<=0)return;
        var transform=source.getTransform();
        double deviceScale=Math.max(Math.hypot(transform.getScaleX(),transform.getShearY()),Math.hypot(transform.getShearX(),transform.getScaleY()));
        int scale=Math.max(1,Math.min(4,(int)Math.ceil(deviceScale-1e-6)));
        var image=sprite(new SpriteKey(card,width,height,scale,available));
        var g=(Graphics2D)source.create();g.translate(x,y);g.scale(1.0/scale,1.0/scale);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(image,0,0,null);g.dispose();
    }
    private static synchronized BufferedImage sprite(SpriteKey key) {
        var image=SPRITES.get(key);if(image!=null)return image;
        int w=(int)Math.ceil(key.width*113.0/110*key.scale),h=(int)Math.ceil(key.height*163.0/158*key.scale);
        image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB_PRE);
        var g=image.createGraphics();g.scale(key.scale,key.scale);
        if(key.card instanceof PartyCard card)paintRaw(g,card,0,0,key.width,key.height,key.available);
        else if(key.card instanceof CardType card)paintRaw(g,card,0,0,key.width,key.height,key.available);
        else backRaw(g,0,0,key.width,key.height);
        g.dispose();
        long pixels=(long)w*h;
        if(pixels<=MAX_PIXELS) {
            while(!SPRITES.isEmpty() && (cachedPixels+pixels>MAX_PIXELS || SPRITES.size()>=256)) {
                var iterator=SPRITES.entrySet().iterator();var old=iterator.next().getValue();
                cachedPixels-=(long)old.getWidth()*old.getHeight();iterator.remove();
            }
            SPRITES.put(key,image);cachedPixels+=pixels;
        }
        return image;
    }
    private static void paintRaw(Graphics2D source, PartyCard type, int x, int y, int width, int height, boolean available) {
        paintFace(source, x, y, width, height, available, PartyArt.color(type), type.title.toUpperCase(),
                PartyArt.caption(type),g -> PartyArt.icon(g,type,ICON_X,ICON_Y,ICON_PIXEL));
    }
    private static void paintRaw(Graphics2D source, CardType type, int x, int y, int width, int height, boolean available) {
        paintFace(source, x, y, width, height, available, PixelArt.color(type), type==CardType.SKIP?"CATNAP":type.name(),
                PartyArt.caption(type==CardType.SKIP?PartyCard.CATNAP:PartyCard.valueOf(type.name())),
                g -> PixelArt.icon(g,type,ICON_X,ICON_Y,ICON_PIXEL));
    }
    private static void paintFace(Graphics2D source,int x,int y,int width,int height,boolean available,Color color,String title,String caption,java.util.function.Consumer<Graphics2D> icon) {
        Graphics2D g = (Graphics2D) source.create(); g.translate(x, y); g.scale(width / 110.0, height / 158.0);
        PixelArt.box(g, 3, 5, 110, 158, UiStyle.SHADOW, UiStyle.SHADOW);
        PixelArt.box(g, 0, 0, 110, 158, UiStyle.INK, UiStyle.SHADOW);
        PixelArt.box(g, 5, 5, 100, 148, color, color);
        g.setColor(color.darker()); g.fill(ART_BOX);
        for (int i = 0; i < 6; i++) { g.setColor(new Color(255, 255, 255, 15)); g.fillRect(11 + i * 15, 30, 6, 94); }
        g.setColor(UiStyle.SHADOW); g.setFont(UiStyle.font(title.length()>9?10:title.length()>6?14:16,true));
        if(title.length()>12) { int space=title.lastIndexOf(' ');centered(g,title.substring(0,space),55,15);centered(g,title.substring(space+1),55,26); }
        else centered(g,title,55,23);
        Graphics2D illustration = (Graphics2D) g.create();
        illustration.clip(ART_BOX);
        icon.accept(illustration);
        illustration.dispose();
        g.setColor(UiStyle.SHADOW);g.setFont(UiStyle.font(8,true));
        centered(g,caption,55,143);
        if (!available) { g.setColor(new Color(24, 22, 43, 165)); g.fillRect(4, 4, 102, 150); }
        g.dispose();
    }
    static void back(Graphics2D source, int x, int y, int w, int h) {
        paintCached(source,null,x,y,w,h,true);
    }
    private static void backRaw(Graphics2D source, int x, int y, int w, int h) {
        Graphics2D g = (Graphics2D) source.create(); g.translate(x, y); g.scale(w / 110.0, h / 158.0);
        PixelArt.box(g, 3, 5, 110, 158, UiStyle.SHADOW, UiStyle.SHADOW);
        PixelArt.box(g, 0, 0, 110, 158, UiStyle.INK, UiStyle.SHADOW);
        PixelArt.box(g, 6, 6, 98, 146, UiStyle.PURPLE, UiStyle.LILAC);
        g.setColor(new Color(137, 103, 176));
        for (int row = 0; row < 9; row++) for (int col = 0; col < 6; col++)
            if ((row + col) % 2 == 0) g.fillRect(14 + col * 14, 14 + row * 15, 5, 5);
        PixelArt.cat(g, 13, 43, 3, UiStyle.LILAC, PixelArt.Mood.CALM, false);
        PixelArt.centeredWord(g, "BC", 55, 126, 2, UiStyle.GOLD); g.dispose();
    }
    static void centered(Graphics2D g, String text, int x, int y) { g.drawString(text, x - g.getFontMetrics().stringWidth(text) / 2, y); }
}
