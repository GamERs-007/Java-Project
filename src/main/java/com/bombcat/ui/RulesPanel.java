package com.bombcat.ui;

import com.bombcat.engine.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

final class RulesPanel extends GameScreen {
    enum Section { HOW_TO_PLAY, BOMBCAT, CARDS, MULTIPLAYER, WINNING, BOMB_RISK }
    private Section section=Section.HOW_TO_PLAY;
    private int galleryPage;
    private final ArcadeButton previous,next;
    private final Map<Section,ArcadeButton> tabs=new EnumMap<>(Section.class);
    RulesPanel(Runnable menu,Consumer<Boolean> motion) {
        button("MAIN MENU","rulesMenu",978,14,180,40,menu);
        int i=0;
        for(var s:Section.values()) {int x=27+i++*191;tabs.put(s,button(s.name().replace('_',' '),s.name(),x,87,177,43,()->{section=s;refresh();}));}
        previous=button("<","previousCards",375,664,74,43,()->{galleryPage--;refresh();});
        next=button(">","nextCards",731,664,74,43,()->{galleryPage++;refresh();});
        button("MOTION","motion",942,682,210,38,()->{setReducedMotion(!reduced);motion.accept(reduced);});
        refresh();
    }
    Section section() {return section;}
    List<PartyCard> visibleCards() {return Arrays.stream(PartyCard.values()).skip(galleryPage*3L).limit(3).toList();}
    private void refresh() {
        tabs.forEach((s,b)->b.accent(section==s?UiStyle.GOLD:UiStyle.LINE));
        previous.setVisible(section==Section.CARDS);next.setVisible(section==Section.CARDS);
        previous.setEnabled(galleryPage>0);next.setEnabled((galleryPage+1)*3<PartyCard.values().length);repaint();
    }
    @Override protected void paintScene(Graphics2D g) {
        title(g,"BOMB CAT / THE HOUSE RULES");
        center(g,"Motion: "+(reduced?"REDUCED":"FULL"),1047,668,12,UiStyle.MUTED);
        if(section==Section.CARDS) {gallery(g);return;}
        String heading=switch(section){case HOW_TO_PLAY->"SMALL PAWS. SIMPLE RULES.";case BOMBCAT->"FOUR SECONDS. DON'T BLINK.";case MULTIPLAYER->"KNOW YOUR NEIGHBOURS";case WINNING->"LAST CAT STANDING";case BOMB_RISK->"HOW SPICY IS THE DECK?";default->"";};
        center(g,heading,590,190,28,UiStyle.INK);
        PartyCard[] art=switch(section){case HOW_TO_PLAY->new PartyCard[]{PartyCard.PREDICT,PartyCard.CATNAP,PartyCard.BOMBCAT};case BOMBCAT->new PartyCard[]{PartyCard.KIT,PartyCard.BOMBCAT,PartyCard.PASS_BOMB};case MULTIPLAYER->new PartyCard[]{PartyCard.SWAP,PartyCard.STEAL,PartyCard.PICK_PLAYER};case WINNING->new PartyCard[]{PartyCard.NINE_LIVES,PartyCard.KIT,PartyCard.BOMBCAT};default->new PartyCard[]{PartyCard.BOMBCAT,PartyCard.PREDICT,PartyCard.SHUFFLE};};
        for(int i=0;i<art.length;i++)CardView.paint(g,art[i],130+i*94,265+(i%2)*30,110,158,true);
        if(section==Section.WINNING) CatArt.paint(g,209,455,6,new CatLook(CatLook.Fur.ORANGE,CatLook.Hat.CROWN,CatLook.Face.NONE,CatLook.Outfit.SUIT,CatLook.Accessory.BOW_TIE),PixelArt.Mood.CELEBRATING,false);
        String[] lines=switch(section) {
            case HOW_TO_PLAY -> new String[]{"1  YOUR TURN · Play cards and draw as often as you like, in any order. Newly drawn cards can be played immediately.","2  STOP · Draw at least one card before END TURN. Playing other cards does not count. Skip ends your turn without drawing. Double Trouble requires two draws.","3  BOMBCAT · Defend with Kit or Pass. Once the bomb resolves, your round ends automatically, even if you survive.","Every cat starts with exactly one Kit and one Skip (Catnap). The draw pile has 10 cards per cat, including 20% BombCats."};
            case BOMBCAT -> new String[]{"KIT · Bombs start at 15 seconds. The red player border shrinks with the countdown. Click Kit to defuse.","PASS · Pass to the next living cat and end your turn immediately. Act before zero. There is no pass limit; the remaining countdown carries over.","SAVE · With no Kit or Pass, Nine Lives plays automatically into PLAYED. With no defense at all, END TURN explodes the bomb; AI cats do this automatically.","Saved bombs return to the bottom of the draw pile. Exploded bombs leave the game."};
            case MULTIPLAYER -> new String[]{"SOLO · You and one AI cat. PARTY · You and two to four AI cats. Outfits never change the rules.","Turns follow the arrows around the table. Reverse changes direction. Eliminated cats are skipped.","Swap, Steal and You, Draw Now! highlight valid cats. Choose a cat, then select a hidden card for Steal. Cancel or Escape backs out.","Catnap skips your own turn and ends it immediately without drawing. Required Draw Two draws must be completed first."};
            case WINNING -> new String[]{"The last living cat wins. Eliminated cats stay at the table so you can watch the remaining chaos.","PLAY AGAIN deals a fresh match with the same cats and outfits. Main Menu lets you change the setup.","Every explosion removes one bomb. Defusing returns it, keeping the game moving toward one survivor.","Hover a card for its rule. Visit CARDS for the complete illustrated collection."};
            case BOMB_RISK -> new String[]{"Bomb Risk is the deck-wide chance: BombCats in the draw pile divided by cards in the draw pile.","After dealing Kit and Skip, the draw pile has 10 cards per cat, including 20% BombCats. Starting hands are excluded.","The numbers update after every draw, defuse, return and shuffle. Active bombs are excluded; empty pile = 0%.","This is a pile average. Predict can tell you the actual next card. Safe draws remove safe cards, so the remaining risk rises."};
            default -> new String[0];
        };
        int y=260;
        for(String line:lines){y=paragraph(g,line,535,y,540,18,UiStyle.INK)+22;}
        if(section==Section.BOMB_RISK) {PixelArt.box(g,136,487,300,120,UiStyle.PANEL,UiStyle.CORAL);center(g,"20 CARDS / 4 BOMBCATS",286,522,16,UiStyle.INK);center(g,"RISK 20.0%",286,563,28,UiStyle.CORAL);}
    }
    private void gallery(Graphics2D g) {
        center(g,"THE CARD COLLECTION",590,180,25,UiStyle.INK);
        var cards=visibleCards();
        for(int i=0;i<cards.size();i++) {
            var card=cards.get(i);int x=(1180-cards.size()*377+31)/2+i*377;
            PixelArt.box(g,x,211,346,426,UiStyle.PANEL,UiStyle.LINE);
            CardView.paint(g,card,x+107,230,132,190,true);
            int y=paragraph(g,card.description,x+20,454,305,16,UiStyle.INK)+8;
            paragraph(g,card.detail(),x+20,y,305,13,UiStyle.MUTED);
        }
        center(g,(galleryPage*3+1)+"–"+Math.min(PartyCard.values().length,(galleryPage+1)*3)+" / "+PartyCard.values().length,590,692,18,UiStyle.GOLD);
    }
}
