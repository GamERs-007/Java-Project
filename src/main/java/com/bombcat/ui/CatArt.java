package com.bombcat.ui;

import com.bombcat.engine.CatLook;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;

/** Layered accessories use the shared seated-cat silhouette. */
final class CatArt {
    private record SpriteKey(int scale,CatLook look,PixelArt.Mood mood,boolean blink) {}
    private static final LinkedHashMap<SpriteKey,BufferedImage> SPRITES=new LinkedHashMap<>(64,.75f,true);
    private CatArt() {}
    static Color fur(CatLook look) {
        return switch(look.fur()) {
            case ORANGE -> UiStyle.GOLD; case BLACK -> new Color(68,67,86);
            case WHITE -> new Color(244,236,218); case GRAY -> new Color(150,166,180);
            case CALICO -> new Color(236,211,178); case CREAM -> new Color(224,188,139); case SIAMESE -> new Color(236,217,167);
        };
    }
    static void paint(Graphics2D source,int x,int y,int scale,CatLook look,PixelArt.Mood mood,boolean blink) {
        var image=sprite(new SpriteKey(scale,look,mood,blink));
        source.drawImage(image,x-scale,y-11*scale,null);
    }
    private static synchronized BufferedImage sprite(SpriteKey key) {
        var image=SPRITES.get(key);if(image!=null)return image;
        image=new BufferedImage(32*key.scale,39*key.scale,BufferedImage.TYPE_INT_ARGB_PRE);
        var g=image.createGraphics();paintRaw(g,key.scale,11*key.scale,key.scale,key.look,key.mood,key.blink);g.dispose();
        // Outfit randomization must not grow the sprite cache indefinitely.
        if(SPRITES.size()>=96){var iterator=SPRITES.entrySet().iterator();iterator.next();iterator.remove();}
        SPRITES.put(key,image);return image;
    }
    private static void paintRaw(Graphics2D source,int x,int y,int scale,CatLook look,PixelArt.Mood mood,boolean blink) {
        SeatedCat.paint(source,x,y,28.0*scale,26.0*scale,look.fur(),null,mood,blink);
        Graphics2D g=(Graphics2D)source.create();g.translate(x,y);g.scale(scale*.9,scale*1.1);
        Color cloth=switch(look.outfit()) {case HOODIE->UiStyle.BLUE;case SUIT->UiStyle.SHADOW;case WIZARD_ROBE->UiStyle.PURPLE;case PIRATE_COAT->new Color(115,49,65);case SPACE_SUIT->UiStyle.INK;default->fur(look);};
        if(look.outfit()!=CatLook.Outfit.NONE) {
            rect(g,7,15,15,5,cloth);rect(g,8,20,4,1,cloth);rect(g,17,20,4,1,cloth);
            switch(look.outfit()) {
                case HOODIE -> {rect(g,9,15,1,3,UiStyle.INK);rect(g,18,15,1,3,UiStyle.INK);rect(g,11,18,6,1,cloth.darker());}
                case SUIT -> {rect(g,12,15,4,4,UiStyle.INK);rect(g,13,16,2,3,UiStyle.CORAL);}
                case WIZARD_ROBE -> {PixelArt.star(g,9,15,1,UiStyle.GOLD);rect(g,19,16,1,3,UiStyle.GOLD);}
                case PIRATE_COAT -> {rect(g,13,15,2,5,UiStyle.GOLD);rect(g,8,15,3,1,UiStyle.GOLD);}
                case SPACE_SUIT -> {rect(g,10,16,7,3,UiStyle.LINE);rect(g,11,17,2,1,UiStyle.MINT);rect(g,15,17,1,1,UiStyle.CORAL);}
                default -> {}
            }
        }
        switch(look.accessory()) {
            case BOW_TIE -> {rect(g,10,14,3,2,UiStyle.CORAL);rect(g,15,14,3,2,UiStyle.CORAL);rect(g,13,15,2,1,UiStyle.SHADOW);}
            case SCARF -> {rect(g,7,14,15,2,UiStyle.CORAL);rect(g,18,16,3,5,UiStyle.CORAL);rect(g,18,20,3,1,UiStyle.GOLD);}
            case GOLD_CHAIN -> {rect(g,9,14,1,3,UiStyle.GOLD);rect(g,18,14,1,3,UiStyle.GOLD);rect(g,10,17,8,1,UiStyle.GOLD);}
            case FISH_NECKLACE -> {rect(g,10,14,8,1,UiStyle.LINE);rect(g,12,16,4,2,UiStyle.BLUE);rect(g,16,15,2,4,UiStyle.BLUE);rect(g,12,16,1,1,UiStyle.SHADOW);}
            case BACKPACK -> {rect(g,22,13,4,7,UiStyle.MINT);rect(g,23,15,2,3,UiStyle.FELT);rect(g,20,14,1,5,UiStyle.MINT);}
            default -> {}
        }
        switch(look.face()) {
            case GLASSES -> {outline(g,6,6,6,5,UiStyle.SHADOW);outline(g,16,6,6,5,UiStyle.SHADOW);rect(g,12,8,4,1,UiStyle.SHADOW);rect(g,7,7,1,1,UiStyle.INK);rect(g,17,7,1,1,UiStyle.INK);}
            case SUNGLASSES -> {rect(g,5,7,8,3,UiStyle.SHADOW);rect(g,15,7,8,3,UiStyle.SHADOW);rect(g,12,7,4,1,UiStyle.SHADOW);rect(g,7,7,2,1,UiStyle.BLUE);rect(g,17,7,2,1,UiStyle.BLUE);}
            case MONOCLE -> {outline(g,16,6,6,5,UiStyle.GOLD);rect(g,22,10,1,5,UiStyle.GOLD);}
            case EYEPATCH -> {rect(g,16,6,6,4,UiStyle.SHADOW);rect(g,6,5,14,1,UiStyle.SHADOW);}
            default -> {}
        }
        switch(look.hat()) {
            case CAP -> {rect(g,6,-1,16,4,UiStyle.BLUE);rect(g,15,2,12,2,UiStyle.BLUE);rect(g,8,0,3,1,UiStyle.INK);}
            case COWBOY -> {rect(g,8,-4,12,7,new Color(150,99,63));rect(g,2,2,24,2,UiStyle.GOLD);rect(g,7,0,14,2,UiStyle.SHADOW);}
            case WIZARD -> {rect(g,5,1,18,3,UiStyle.PURPLE);rect(g,8,-3,12,4,UiStyle.PURPLE);rect(g,11,-7,6,4,UiStyle.PURPLE);rect(g,13,-10,2,3,UiStyle.PURPLE);PixelArt.star(g,12,-3,1,UiStyle.GOLD);}
            case TOP_HAT -> {rect(g,8,-7,12,9,UiStyle.SHADOW);rect(g,4,2,20,2,UiStyle.SHADOW);rect(g,8,-1,12,2,UiStyle.CORAL);}
            case BEANIE -> {rect(g,6,-1,16,4,UiStyle.CORAL);rect(g,9,-3,10,3,UiStyle.CORAL);rect(g,12,-5,4,2,UiStyle.INK);rect(g,6,2,16,2,UiStyle.INK);}
            case CROWN -> {rect(g,6,-1,16,4,UiStyle.GOLD);rect(g,6,-4,3,4,UiStyle.GOLD);rect(g,13,-5,3,4,UiStyle.GOLD);rect(g,20,-4,2,4,UiStyle.GOLD);rect(g,13,0,2,2,UiStyle.CORAL);}
            default -> {}
        }
        g.dispose();
    }
    private static void rect(Graphics2D g,int x,int y,int w,int h,Color c) {g.setColor(c);g.fillRect(x,y,w,h);}
    private static void outline(Graphics2D g,int x,int y,int w,int h,Color c) {g.setColor(c);g.drawRect(x,y,w-1,h-1);}
}
