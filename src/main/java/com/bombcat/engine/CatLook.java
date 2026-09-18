package com.bombcat.engine;

import java.util.*;

/** Cosmetic data only. This random stream never touches deck order or AI decisions. */
public record CatLook(Fur fur, Hat hat, Face face, Outfit outfit, Accessory accessory) {
    public enum Fur { ORANGE, BLACK, WHITE, GRAY, CALICO, CREAM, SIAMESE }
    public enum Hat { NONE, CAP, COWBOY, WIZARD, TOP_HAT, BEANIE, CROWN }
    public enum Face { NONE, GLASSES, SUNGLASSES, MONOCLE, EYEPATCH }
    public enum Outfit { NONE, HOODIE, SUIT, WIZARD_ROBE, PIRATE_COAT, SPACE_SUIT }
    public enum Accessory { NONE, BOW_TIE, SCARF, GOLD_CHAIN, FISH_NECKLACE, BACKPACK }
    public enum Part { FUR, HAT, FACE, OUTFIT, ACCESSORY }
    public static final CatLook DEFAULT = new CatLook(Fur.ORANGE, Hat.NONE, Face.NONE, Outfit.NONE, Accessory.NONE);
    public CatLook { Objects.requireNonNull(fur); Objects.requireNonNull(hat); Objects.requireNonNull(face); Objects.requireNonNull(outfit); Objects.requireNonNull(accessory); }
    private static <T> T pick(T[] values, Random random) { return values[random.nextInt(values.length)]; }
    public static CatLook random(Random random) { return new CatLook(pick(Fur.values(),random),pick(Hat.values(),random),pick(Face.values(),random),pick(Outfit.values(),random),pick(Accessory.values(),random)); }
    private static <T> T cycle(T[] values, int index, int delta) { return values[Math.floorMod(index+delta,values.length)]; }
    public CatLook cycle(Part part, int delta) {
        return new CatLook(part==Part.FUR?cycle(Fur.values(),fur.ordinal(),delta):fur,
                part==Part.HAT?cycle(Hat.values(),hat.ordinal(),delta):hat,
                part==Part.FACE?cycle(Face.values(),face.ordinal(),delta):face,
                part==Part.OUTFIT?cycle(Outfit.values(),outfit.ordinal(),delta):outfit,
                part==Part.ACCESSORY?cycle(Accessory.values(),accessory.ordinal(),delta):accessory);
    }
    public String label(Part part) {
        return (switch(part) {case FUR->fur.name();case HAT->hat.name();case FACE->face.name();case OUTFIT->outfit.name();case ACCESSORY->accessory.name();}).replace('_',' ');
    }
}
