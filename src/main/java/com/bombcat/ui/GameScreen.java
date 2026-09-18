package com.bombcat.ui;

import javax.swing.*;
import java.awt.*;
import java.util.*;

/** Shared pixel-room canvas and scaled arcade controls for setup and the rulebook. */
abstract class GameScreen extends JPanel {
    private final Map<Component,Rectangle> positions=new LinkedHashMap<>();
    protected boolean reduced;
    GameScreen() {setLayout(null);setPreferredSize(new Dimension(1180,760));}
    protected ArcadeButton button(String label,String name,int x,int y,int w,int h,Runnable action) {
        var b=new ArcadeButton(label,action,SoundHooks.SILENT).accent(UiStyle.GOLD);b.setName(name);
        positions.put(b,new Rectangle(x,y,w,h));add(b);return b;
    }
    void setReducedMotion(boolean value) {reduced=value;for(var c:positions.keySet())if(c instanceof ArcadeButton b)b.setReducedMotion(value);repaint();}
    @Override public void doLayout() {positions.forEach((c,r)->c.setBounds((int)(r.x*getWidth()/1180.0),(int)(r.y*getHeight()/760.0),(int)(r.width*getWidth()/1180.0),(int)(r.height*getHeight()/760.0)));}
    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);var g=(Graphics2D)graphics.create();g.scale(getWidth()/1180.0,getHeight()/760.0);
        g.setColor(UiStyle.BACKGROUND);g.fillRect(0,0,1180,760);
        for(int y=16;y<760;y+=32)for(int x=16;x<1180;x+=32){g.setColor(new Color(37,34,56));g.fillRect(x,y,3,3);}
        g.setColor(UiStyle.PANEL);g.fillRect(0,0,1180,64);g.fillRect(0,731,1180,29);
        paintScene(g);g.dispose();
    }
    protected abstract void paintScene(Graphics2D g);
    protected static void title(Graphics2D g,String title) {text(g,title,30,42,22,UiStyle.GOLD);}
    protected static void text(Graphics2D g,String s,int x,int y,int size,Color c) {g.setFont(UiStyle.font(size,true));g.setColor(c);g.drawString(s,x,y);}
    protected static void center(Graphics2D g,String s,int x,int y,int size,Color c) {g.setFont(UiStyle.font(size,true));g.setColor(c);CardView.centered(g,s,x,y);}
    protected static int paragraph(Graphics2D g,String s,int x,int y,int width,int size,Color color) {
        g.setFont(UiStyle.font(size,false));g.setColor(color);String line="";
        for(String word:s.split(" ")) {String candidate=line.isEmpty()?word:line+" "+word;if(g.getFontMetrics().stringWidth(candidate)>width&&!line.isEmpty()){g.drawString(line,x,y);y+=size+8;line=word;}else line=candidate;}
        if(!line.isEmpty()){g.drawString(line,x,y);y+=size+8;}return y;
    }
}
