package com.bombcat.ui;

import com.bombcat.engine.*;
import org.junit.jupiter.api.Test;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class CatStyleTest {
    @Test void referenceCoatsAndOutfitsRenderWithClearTransparentSilhouettes() throws Exception {
        var sheet=new BufferedImage(1200,840,BufferedImage.TYPE_INT_RGB);var g=sheet.createGraphics();
        g.setColor(new Color(246,245,241));g.fillRect(0,0,1200,840);
        var coats=new CatLook.Fur[]{CatLook.Fur.WHITE,CatLook.Fur.CALICO,CatLook.Fur.ORANGE,CatLook.Fur.GRAY,CatLook.Fur.SIAMESE,CatLook.Fur.BLACK};
        for(int i=0;i<coats.length;i++) {
            SeatedCat.paint(g,35+i*195,44,160,160,coats[i],null,PixelArt.Mood.CALM,false);
            g.setColor(SeatedCat.OUT);g.setFont(UiStyle.font(15,true));g.drawString(coats[i].name(),72+i*195,231);
            var image=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);var cg=image.createGraphics();
            SeatedCat.paint(cg,0,0,32,32,coats[i],null,PixelArt.Mood.CALM,false);cg.dispose();
            assertEquals(0,image.getRGB(0,0));assertEquals(SeatedCat.OUT.getRGB(),image.getRGB(5,1));
            assertEquals(SeatedCat.OUT.getRGB(),image.getRGB(30,18));
        }
        var random=new Random(47);
        for(int i=0;i<6;i++)CatArt.paint(g,30+i*195,310,6,CatLook.random(random),PixelArt.Mood.CALM,false);
        for(int i=0;i<PartyCard.values().length;i++)CardView.paint(g,PartyCard.values()[i],10+i*91,570,83,120,true);
        g.setColor(SeatedCat.OUT);g.setFont(UiStyle.font(20,true));g.drawString("SEATED CATS / COATS · OUTFITS · SHARED CARD ART",30,785);g.dispose();
        Files.createDirectories(Path.of("target/cat-style-preview"));
        javax.imageio.ImageIO.write(sheet,"png",Path.of("target/cat-style-preview/seated-cats.png").toFile());
    }
}
