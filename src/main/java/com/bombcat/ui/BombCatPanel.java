package com.bombcat.ui;

import com.bombcat.engine.CatLook;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;

/** Game navigation only. Solo and Party share the tested timed-threat table and engine. */
public final class BombCatPanel extends JPanel {
    private final CardLayout pages=new CardLayout();
    private final Random seeds=new Random();
    private final PixelScene titleScene=new PixelScene(PixelScene.Kind.TITLE);
    private final PartyTable table=new PartyTable(this::mainMenu);
    private final SetupPanel setup=new SetupPanel(this::mainMenu,(count,look)->beginMatch(count,seeds.nextLong(),look));
    private final RulesPanel rules=new RulesPanel(this::mainMenu,this::setReducedMotion);
    private final Timer frames=new Timer(UiStyle.FRAME_DELAY_MS,e->frame());
    private String activePage="menu";
    private boolean reduced,closed;
    private BufferedImage outgoing;
    private long transitionAt;

    public BombCatPanel() {
        setLayout(pages);setBackground(UiStyle.BACKGROUND);setPreferredSize(new Dimension(1180,850));
        add(menu(),"menu");add(setup,"setup");add(rules,"rules");add(table,"game");
        UiStyle.apply(this);frames.setCoalesce(true);frames.start();
    }
    private JPanel menu() {
        titleScene.setLayout(new BorderLayout());
        JPanel side=new JPanel(new GridBagLayout());side.setPreferredSize(new Dimension(375,600));
        JPanel choices=new JPanel(new GridLayout(0,1,0,17));choices.setPreferredSize(new Dimension(285,330));
        JLabel heading=new JLabel("SMALL PAWS. BIG CHAOS.",SwingConstants.CENTER);heading.setFont(UiStyle.font(20,true));choices.add(heading);
        choices.add(button("PLAY",()->{setup.showMode();navigate("setup");}));
        choices.add(button("RULES",()->navigate("rules")));
        choices.add(button("EXIT",()->{shutdown();Window window=SwingUtilities.getWindowAncestor(this);if(window!=null)window.dispose();}));
        choices.add(new JLabel("SOLO / PARTY · 2–5 CATS",SwingConstants.CENTER));
        side.add(choices);titleScene.add(side,BorderLayout.EAST);titleScene.setBorder(new EmptyBorder(20,15,20,35));return titleScene;
    }
    private ArcadeButton button(String label,Runnable action) {
        var b=new ArcadeButton(label,()->{if(!closed&&outgoing==null)action.run();},SoundHooks.SILENT).accent(UiStyle.GOLD);b.setName(label.toLowerCase());return b;
    }
    void begin(long seed) {beginMatch(2,seed,setup.look());}
    void beginParty(int count,long seed) {beginMatch(count,seed,setup.look());}
    private void beginMatch(int count,long seed,CatLook look) {
        if(closed)return;capture();table.start(count,seed,reduced,look);showPage("game");
    }
    void setReducedMotion(boolean value) {
        reduced=value;table.setReducedMotion(value);setup.setReducedMotion(value);rules.setReducedMotion(value);titleScene.setAnimations(!value);
        for(Component c:titleScene.getComponents())setButtonMotion(c,value);
        if(value)outgoing=null;repaint();
    }
    private void setButtonMotion(Component c,boolean value) {if(c instanceof ArcadeButton b)b.setReducedMotion(value);if(c instanceof Container p)for(Component child:p.getComponents())setButtonMotion(child,value);}
    private void mainMenu() {capture();table.stop();showPage("menu");}
    private void navigate(String page) {capture();table.stop();showPage(page);}
    private void showPage(String page) {activePage=page;pages.show(this,page);frames.start();revalidate();repaint();}
    String activePage() {return activePage;}
    private void capture() {
        outgoing=null;
        if(!reduced&&getWidth()>0&&getHeight()>0){outgoing=new BufferedImage(getWidth(),getHeight(),BufferedImage.TYPE_INT_RGB);var g=outgoing.createGraphics();super.paint(g);g.dispose();transitionAt=System.nanoTime();}
    }
    private void frame() {
        if(outgoing!=null&&System.nanoTime()-transitionAt>=180_000_000L)outgoing=null;
        repaint();
        if(outgoing==null&&(activePage.equals("game")||activePage.equals("rules")))frames.stop();
    }
    @Override public void paint(Graphics graphics) {
        super.paint(graphics);
        if(outgoing!=null){float alpha=(float)(1-Motion.smooth((System.nanoTime()-transitionAt)/180_000_000.0));var g=(Graphics2D)graphics.create();g.setComposite(AlphaComposite.SrcOver.derive(alpha));g.drawImage(outgoing,0,0,getWidth(),getHeight(),null);g.dispose();}
    }
    public void shutdown() {closed=true;table.stop();frames.stop();outgoing=null;}
    boolean animationRunning() {return frames.isRunning();}
}
