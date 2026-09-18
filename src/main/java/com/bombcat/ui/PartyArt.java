package com.bombcat.ui;

import com.bombcat.engine.*;
import java.awt.*;

/** Shared palette and icon routing for card faces, gallery and action reveals. */
final class PartyArt {
    static final int ICON_SIZE = 20;
    private static final java.util.List<Color> HAND_COLORS=java.util.List.of(UiStyle.MINT,UiStyle.GOLD,UiStyle.CORAL,UiStyle.BLUE,UiStyle.LILAC);
    // Compute once; preserve the existing card order within each color group.
    static final java.util.List<PartyCard> HAND_ORDER=java.util.Arrays.stream(PartyCard.values())
            .sorted(java.util.Comparator.comparingInt(card->HAND_COLORS.indexOf(color(card)))).toList();
    private PartyArt() {}
    static Color color(PartyCard card) {
        return switch(card) {case BOMBCAT,PASS_BOMB,PICK_PLAYER->UiStyle.CORAL;case KIT,NINE_LIVES->UiStyle.MINT;case PREDICT,REPOSITION,SWAP->UiStyle.LILAC;case CATNAP,REVERSE,STEAL->UiStyle.GOLD;default->UiStyle.BLUE;};
    }
    static String caption(PartyCard card) {
        return switch(card) {case BOMBCAT->"TICK. TICK. MEOW.";case KIT->"ONE MORE CHANCE";case PREDICT->"SNEAK A PEEK";case CATNAP->"SKIP";case PASS_BOMB->"YOUR PROBLEM NOW";case SWAP->"TRADING TROUBLE";case STEAL->"FIVE-PAW DISCOUNT";case REVERSE->"WRONG WAY, CAT!";case DOUBLE_TROUBLE->"TWICE THE SPICE";case SHUFFLE->"SHAKE THINGS UP";case PICK_PLAYER->"YES, YOU!";case NINE_LIVES->"NOT MY LAST MEOW";case REPOSITION->"BACK IN THE PILE";};
    }
    static void icon(Graphics2D source,PartyCard card,int x,int y,int pixel) {
        DetailedCardArt.paint(source,card,x,y,ICON_SIZE*pixel);
    }
}
