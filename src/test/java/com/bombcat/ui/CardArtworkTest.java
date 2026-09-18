package com.bombcat.ui;

import com.bombcat.engine.*;
import org.junit.jupiter.api.Test;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class CardArtworkTest {
    @Test void cachedCatsKeepTallHatsAccessoriesAndCelebrationStars() throws Exception {
        var raw=CatArt.class.getDeclaredMethod("paintRaw",Graphics2D.class,int.class,int.class,int.class,CatLook.class,PixelArt.Mood.class,boolean.class);
        raw.setAccessible(true);var random=new java.util.Random(42);
        for(int scale:new int[]{3,8})for(var hat:CatLook.Hat.values())for(var mood:PixelArt.Mood.values()) {
            var look=CatLook.random(random);look=new CatLook(look.fur(),hat,look.face(),look.outfit(),look.accessory());
            var actual=new BufferedImage(35*scale,37*scale,BufferedImage.TYPE_INT_ARGB);
            var expected=new BufferedImage(actual.getWidth(),actual.getHeight(),BufferedImage.TYPE_INT_ARGB);
            var a=actual.createGraphics();var b=expected.createGraphics();
            CatArt.paint(a,2*scale,11*scale,scale,look,mood,false);raw.invoke(null,b,2*scale,11*scale,scale,look,mood,false);a.dispose();b.dispose();
            assertArrayEquals(expected.getRGB(0,0,expected.getWidth(),expected.getHeight(),null,0,expected.getWidth()),
                    actual.getRGB(0,0,actual.getWidth(),actual.getHeight(),null,0,actual.getWidth()),hat+" / "+mood);
        }
    }
    @Test void cachedCardsPreserveTheFaceAndShadowAtNativeAndHiDpiSizes() throws Exception {
        var raw=CardView.class.getDeclaredMethod("paintRaw",Graphics2D.class,PartyCard.class,int.class,int.class,int.class,int.class,boolean.class);
        raw.setAccessible(true);
        for(int scale:new int[]{1,2})for(int width:new int[]{55,88,110,198})for(boolean available:new boolean[]{false,true})for(var card:PartyCard.values()) {
            int height=width*158/110;
            var actual=new BufferedImage((width+12)*scale,(height+12)*scale,BufferedImage.TYPE_INT_RGB);
            var expected=new BufferedImage(actual.getWidth(),actual.getHeight(),BufferedImage.TYPE_INT_RGB);
            var a=actual.createGraphics();var b=expected.createGraphics();
            for(var g:new Graphics2D[]{a,b}){g.setColor(UiStyle.FELT);g.fillRect(0,0,actual.getWidth(),actual.getHeight());g.scale(scale,scale);}
            CardView.paint(a,card,2,2,width,height,available);raw.invoke(null,b,card,2,2,width,height,available);a.dispose();b.dispose();
            for(int y=0;y<actual.getHeight();y++)for(int x=0;x<actual.getWidth();x++) {
                int ac=actual.getRGB(x,y),ex=expected.getRGB(x,y);
                // Pre-multiplied alpha can round a channel by one on translucent dimming/stripes.
                for(int shift:new int[]{0,8,16})if(Math.abs(((ac>>shift)&255)-((ex>>shift)&255))>2)
                    fail(card+" changed at "+width+"px / "+scale+"x, "+x+","+y);
            }
        }
    }
    @Test void everyUnclippedIconFitsTheBoxWithRoomOnEverySide() {
        for(var card:PartyCard.values()) {
            var image=new BufferedImage(150,190,BufferedImage.TYPE_INT_ARGB);var g=image.createGraphics();
            // Deliberately no clip: this catches bad coordinates rather than hiding overflow.
            PartyArt.icon(g,card,20+CardView.ICON_X,20+CardView.ICON_Y,CardView.ICON_PIXEL);g.dispose();
            int painted=0;
            var box=new Rectangle(CardView.ART_BOX);box.translate(20,20);
            var margin=new Rectangle(box.x+4,box.y+4,box.width-8,box.height-8);
            for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)if((image.getRGB(x,y)>>>24)!=0) {
                painted++;assertTrue(margin.contains(x,y),card+" overflows its padded icon box at "+x+","+y);
            }
            assertTrue(painted>120,card+" must have visible art");
        }
        for(var card:CardType.values()) {
            var image=new BufferedImage(150,190,BufferedImage.TYPE_INT_ARGB);var g=image.createGraphics();
            PixelArt.icon(g,card,20+CardView.ICON_X,20+CardView.ICON_Y,4);g.dispose();
            var box=new Rectangle(CardView.ART_BOX);box.translate(20,20);
            for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)if((image.getRGB(x,y)>>>24)!=0)assertTrue(box.contains(x,y));
        }
        assertEquals(UiStyle.GOLD,PartyArt.color(PartyCard.CATNAP));
    }
    @Test void sharedCardsMatchAcrossModesAndRenderedSheetShowsBothSizes() throws Exception {
        for(var type:CardType.values()) {
            var party=type==CardType.SKIP?PartyCard.CATNAP:PartyCard.valueOf(type.name());
            var a=new BufferedImage(40,40,BufferedImage.TYPE_INT_ARGB);var b=new BufferedImage(40,40,BufferedImage.TYPE_INT_ARGB);
            var ga=a.createGraphics();var gb=b.createGraphics();PixelArt.icon(ga,type,0,0,2);PartyArt.icon(gb,party,0,0,2);ga.dispose();gb.dispose();
            for(int y=0;y<40;y++)for(int x=0;x<40;x++)assertEquals(a.getRGB(x,y),b.getRGB(x,y));
        }
        Graphics2D g;
        Files.createDirectories(Path.of("target/card-art-preview"));
        var cards=PartyCard.values();int sheetHeight=67+((cards.length+3)/4)*448;
        var sheet=new BufferedImage(1160,sheetHeight,BufferedImage.TYPE_INT_RGB);g=sheet.createGraphics();g.setColor(UiStyle.BACKGROUND);g.fillRect(0,0,1160,sheetHeight);
        g.setColor(UiStyle.INK);g.setFont(UiStyle.font(24,true));g.drawString("BOMBCAT / CARD ART CLEANUP",28,36);
        for(int i=0;i<cards.length;i++) {
            int x=38+i%4*284,y=67+i/4*448;
            CardView.paint(g,cards[i],x+27,y,198,284,true);
            CardView.paint(g,cards[i],x+83,y+304,88,126,true);
        }
        g.dispose();javax.imageio.ImageIO.write(sheet,"png",Path.of("target/card-art-preview/redrawn-cards.png").toFile());
        var all=new BufferedImage(1480,415,BufferedImage.TYPE_INT_RGB);g=all.createGraphics();g.setColor(UiStyle.BACKGROUND);g.fillRect(0,0,1480,415);
        int x=12;for(var card:PartyCard.values()){CardView.paint(g,card,x,20,100,144,true);x+=112;}
        x=12;for(var card:CardType.values()){CardView.paint(g,card,x,210,110,158,true);x+=140;}
        g.setColor(UiStyle.INK);g.setFont(UiStyle.font(18,true));g.drawString("SOLO MODE / SHARED ARTWORK",590,280);
        g.dispose();javax.imageio.ImageIO.write(all,"png",Path.of("target/card-art-preview/full-deck.png").toFile());
        var remaining=new BufferedImage(1160,500,BufferedImage.TYPE_INT_RGB);g=remaining.createGraphics();
        g.setColor(UiStyle.BACKGROUND);g.fillRect(0,0,1160,500);
        var updated=new PartyCard[]{PartyCard.BOMBCAT,PartyCard.KIT,PartyCard.PREDICT,PartyCard.REPOSITION};
        for(int i=0;i<updated.length;i++) {
            CardView.paint(g,updated[i],22+i*230,20,198,284,true);
            CardView.paint(g,updated[i],77+i*230,334,88,126,true);
        }
        CardView.paint(g,PartyCard.SWAP,942,20,198,284,true);
        CardView.paint(g,PartyCard.SWAP,997,334,88,126,true);
        g.dispose();javax.imageio.ImageIO.write(remaining,"png",Path.of("target/card-art-preview/remaining-cards.png").toFile());
    }
}
