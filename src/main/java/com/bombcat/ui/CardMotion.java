package com.bombcat.ui;

import com.bombcat.engine.*;
import java.awt.*;
import java.util.function.Consumer;

/** The original duel's travelling/rotating/flipping card, shared with the party table. */
final class CardMotion {
    private CardMotion() {}
    static void paint(Graphics2D g,CardType card,double x,double y,double size,double rotation,double flip) {
        paint(g,card==null?null:c->CardView.paint(c,card,-55,-79,110,158,true),x,y,size,rotation,flip);
    }
    static void paint(Graphics2D g,PartyCard card,double x,double y,double size,double rotation,double flip) {
        paint(g,card==null?null:c->CardView.paint(c,card,-55,-79,110,158,true),x,y,size,rotation,flip);
    }
    private static void paint(Graphics2D source,Consumer<Graphics2D> face,double x,double y,double size,double rotation,double flip) {
        var g=(Graphics2D)source.create();g.translate(x,y);g.rotate(rotation);
        g.scale(Math.max(.025,Math.abs(flip))*size,size);
        if(face==null || flip<0)CardView.back(g,-55,-79,110,158);else face.accept(g);
        g.dispose();
    }
}
