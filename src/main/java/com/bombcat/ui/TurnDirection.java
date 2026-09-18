package com.bombcat.ui;

import java.awt.*;

/** A lightweight direction indicator driven by the table's existing frame timer. */
final class TurnDirection {
    private double angle;
    void reset() {angle=0;}
    void advance(double seconds,int direction,boolean animate) {
        if(animate)angle=(angle+direction*Math.min(.25,Math.max(0,seconds))*.45)%(Math.PI*2);
    }
    double angle() {return angle;}
    void paintRim(Graphics2D source,int direction) {
        var g=(Graphics2D)source.create();
        for(int i=0;i<8;i++) {
            double a=angle+i*Math.PI/4;
            double x=590+468*Math.cos(a),y=286+176*Math.sin(a);
            double tangent=Math.atan2(direction*176*Math.cos(a),-direction*468*Math.sin(a));
            arrow(g,x,y,tangent,1,UiStyle.GOLD);
        }
        g.dispose();
    }
    void paintHeader(Graphics2D source,int direction) {
        var g=(Graphics2D)source.create();
        g.setColor(UiStyle.LINE);g.setStroke(new BasicStroke(2));g.drawOval(653,10,36,36);
        for(int i=0;i<2;i++) {
            double a=angle+i*Math.PI;
            arrow(g,671+18*Math.cos(a),28+18*Math.sin(a),a+direction*Math.PI/2,.7,UiStyle.GOLD);
        }
        g.setFont(UiStyle.font(15,true));g.setColor(UiStyle.GOLD);
        g.drawString(direction==1?"CLOCKWISE":"COUNTERCLOCKWISE",704,35);
        g.dispose();
    }
    private static void arrow(Graphics2D source,double x,double y,double rotation,double scale,Color color) {
        var g=(Graphics2D)source.create();g.translate(x,y);g.rotate(rotation);g.scale(scale,scale);
        g.setColor(UiStyle.SHADOW);g.fillPolygon(new int[]{-12,-3,-3,12,-3,-3,-12},new int[]{-3,-3,-8,0,8,3,3},7);
        g.setColor(color);g.fillPolygon(new int[]{-10,-2,-2,9,-2,-2,-10},new int[]{-2,-2,-6,0,6,2,2},7);
        g.dispose();
    }
}
