package com.bombcat.ui;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;

/** Cache the soft radial light once; animation changes size, position and opacity. */
final class BlastSprite {
    private record Key(Color core,Color edge) {}
    private static final LinkedHashMap<Key,BufferedImage> SPRITES=new LinkedHashMap<>(32,.75f,true);
    static void paint(Graphics2D source,double x,double y,float radius,Color core,Color edge,double opacity) {
        if(opacity<=0)return;
        var image=sprite(new Key(core,edge));var g=(Graphics2D)source.create();
        g.setComposite(AlphaComposite.SrcOver.derive((float)Math.min(1,opacity)));
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.translate(x-radius,y-radius);g.scale(radius/64,radius/64);g.drawImage(image,0,0,null);g.dispose();
    }
    private static synchronized BufferedImage sprite(Key key) {
        var image=SPRITES.get(key);if(image!=null)return image;
        image=new BufferedImage(128,128,BufferedImage.TYPE_INT_ARGB_PRE);var g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new RadialGradientPaint(new Point2D.Float(64,64),64,new float[]{0,.45f,1},
                new Color[]{key.core,key.edge,new Color(key.edge.getRed(),key.edge.getGreen(),key.edge.getBlue(),0)}));
        g.fill(new Ellipse2D.Float(0,0,128,128));g.dispose();
        if(SPRITES.size()>=32){var iterator=SPRITES.entrySet().iterator();iterator.next();iterator.remove();}
        SPRITES.put(key,image);return image;
    }
    private BlastSprite() {}
}
