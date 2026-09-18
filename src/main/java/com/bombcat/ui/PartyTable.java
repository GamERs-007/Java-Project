package com.bombcat.ui;

import com.bombcat.engine.*;
import com.bombcat.ai.BombCatAI;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;

/** Party presentation reuses the duel's pixel sprites, card backs, easing and particles. */
final class PartyTable extends JPanel {
    private PartyGame game;
    private PartyGame.View view;
    private final Random decisions = new Random();
    private final javax.swing.Timer timer = new javax.swing.Timer(UiStyle.FRAME_DELAY_MS, e -> tick());
    private final Motion.Particles particles = new Motion.Particles();
    private final TurnDirection directionMotion = new TurnDirection();
    private List<CatIdentity> cast = List.of();
    enum Phase { IDLE, ANNOUNCE, EFFECT, RESULT, TURN }
    private Phase phase=Phase.IDLE;
    private long phaseAt;
    private PartyGame.Move pending;
    private PartyGame.View beforeAction, afterAction;
    private int pendingActor, selectedIndex=-1, stealTarget=-1;
    private Rectangle selectedSlot;
    private PartyCard revealed, lastPlayed;
    private Point playOrigin;
    private String resultMessage="";
    private final Deque<String> recent=new ArrayDeque<>();
    private final List<Rectangle> hiddenSlots=new ArrayList<>();
    private final List<Integer> hiddenOrder=new ArrayList<>();
    private final Random stealShuffleRandom=new Random();
    private long shuffleAt;
    private int hiddenHover=-1;
    private int previousActor = -1;
    private long turnAt;
    private final Map<PartyCard,Integer> priorHandX = new EnumMap<>(PartyCard.class);
    private final Map<PartyCard,Integer> displayedHandX = new EnumMap<>(PartyCard.class);
    private final Runnable menu;
    private PartyCard targeting, hover;
    private long lastTick, eventAt, aiAt;
    private PartyGame.Event event;
    private boolean reduced, running;
    private int count;
    private BufferedImage backdrop;
    private int backdropCount;
    private final Map<PartyCard, Rectangle> cards = new EnumMap<>(PartyCard.class);
    private final Rectangle deckRect = new Rectangle(496, 225, 82, 118);
    private final Rectangle cancelRect = new Rectangle(484, 496, 212, 38);
    private final Rectangle restartRect = new Rectangle(360, 550, 215, 48);
    private final Rectangle resultMenuRect = new Rectangle(605, 550, 215, 48);
    private final Rectangle menuRect = new Rectangle(1020, 16, 138, 36);
    private final Rectangle drawRect = new Rectangle(490, 514, 174, 30);
    private final Rectangle endRect = new Rectangle(692, 514, 222, 30);
    PartyTable(Runnable menu) {
        this.menu = menu;
        setPreferredSize(new Dimension(1180, 760)); setBackground(UiStyle.BACKGROUND);
        setToolTipText("");
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                Point p = logical(e); hover = !inputReady() || targeting!=null || stealTarget>=0 ? null : cards.entrySet().stream().filter(c -> c.getValue().contains(p)).map(Map.Entry::getKey).findFirst().orElse(null);
                hiddenHover=-1;
                if(stealTarget>=0 && !busy() && !stealShuffling())for(int i=0;i<hiddenSlots.size();i++)if(hiddenSlots.get(i).contains(p)){hiddenHover=i;break;}
                setCursor(Cursor.getPredefinedCursor(hiddenHover>=0 || hover != null || deckRect.contains(p) || drawRect.contains(p) || endRect.contains(p) || menuRect.contains(p) ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR)); repaint();
            }
        });
        addMouseListener(new MouseAdapter() { @Override public void mousePressed(MouseEvent e) { if(SwingUtilities.isLeftMouseButton(e))click(logical(e)); } });
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancel");
        getActionMap().put("cancel", new AbstractAction() { public void actionPerformed(ActionEvent e) { cancelSelection(); } });
    }
    void start(int seats, long seed, boolean reduced) {
        start(seats,seed,reduced,CatLook.DEFAULT);
    }
    void start(int seats,long seed,boolean reduced,CatLook human) {
        cast=CatIdentity.cast(seats,seed,human);
        deal(seats,seed,reduced);
    }
    private void deal(int seats,long seed,boolean reduced) {
        stop(); count = seats; this.reduced = reduced; decisions.setSeed(seed ^ 0xCA7L);stealShuffleRandom.setSeed(seed ^ 0x57EA1L);
        game = new PartyGame(seats, seed,cast); view = game.view(0); event = game.event();
        targeting = hover = null; cards.clear(); particles.clear();directionMotion.reset();
        phase=Phase.IDLE;pending=null;beforeAction=afterAction=null;stealTarget=-1;selectedSlot=null;revealed=null;lastPlayed=null;resultMessage="";recent.clear();hiddenSlots.clear();
        priorHandX.clear();displayedHandX.clear();previousActor=0;turnAt=System.nanoTime();
        lastTick = eventAt = System.nanoTime(); aiAt = lastTick + 900_000_000L;
        running = true; timer.start(); repaint();
    }
    void stop() { running = false; timer.stop(); targeting = null;stealTarget=-1;phase=Phase.IDLE;pending=null; }
    boolean running() { return running; }
    PartyGame.View observation() { return view; }
    void setReducedMotion(boolean value) { reduced = value; }
    private Point logical(MouseEvent e) { return new Point((int)(e.getX() * 1180.0 / getWidth()), (int)(e.getY() * 760.0 / getHeight())); }
    boolean busy() { return phase!=Phase.IDLE; }
    private boolean inputReady() { return phase==Phase.IDLE || phase==Phase.RESULT || phase==Phase.TURN; }
    Phase phase() {return phase;}
    List<String> recentActions() {return List.copyOf(recent);}
    private void cancelSelection() {
        if(inputReady()){targeting=null;stealTarget=-1;hiddenSlots.clear();hover=null;repaint();}
    }
    private void click(Point p) {
        if (menuRect.contains(p)) { stop(); menu.run(); return; }
        if(view!=null && phase==Phase.IDLE && view.bombOwner()>=0)tick(); // Settle elapsed fuse time before accepting a response.
        if (view == null || !inputReady()) return;
        if(busy())finishPresentation(System.nanoTime());
        if (view.over()) {
            if (restartRect.contains(p)) deal(count, new Random().nextLong(), reduced);
            else if(resultMenuRect.contains(p)){stop();menu.run();}
            return;
        }
        if(view.actor()!=0 || !view.players().get(0).alive())return;
        if(stealTarget>=0) {
            if(cancelRect.contains(p)){cancelSelection();return;}
            if(stealShuffling())return;
            for(int i=0;i<hiddenSlots.size();i++)if(hiddenSlots.get(i).contains(p)) {
                selectedSlot=new Rectangle(hiddenSlots.get(i));
                beginAction(0,new PartyGame.Move(PartyCard.STEAL,stealTarget),hiddenOrder.get(i));return;
            }
            return;
        }
        if (targeting != null) {
            if (cancelRect.contains(p)) { cancelSelection(); return; }
            for (var seat : view.players()) if (seatRect(seat.id()).contains(p)) {
                var move = new PartyGame.Move(targeting, seat.id());
                if (view.legalMoves().contains(move)) {
                    if(targeting==PartyCard.STEAL){stealTarget=seat.id();targeting=null;hover=null;layoutHiddenCards();repaint();}
                    else {targeting=null;beginAction(0,move,-1);}
                }
                return;
            }
            return;
        }
        if(endRect.contains(p)){if(view.legalMoves().contains(PartyGame.Move.endTurn()))beginAction(0,PartyGame.Move.endTurn(),-1);return;}
        if (deckRect.contains(p) || drawRect.contains(p)) { if (view.legalMoves().contains(PartyGame.Move.draw())) beginAction(0,PartyGame.Move.draw(),-1); return; }
        for (var entry : cards.entrySet()) if (entry.getValue().contains(p)) {
            var card = entry.getKey();
            if (view.legalMoves().stream().noneMatch(m -> m.card() == card)) return;
            if (card.targeted()) { targeting=card;hover=null;repaint(); } else beginAction(0,PartyGame.Move.play(card),-1);
            return;
        }
    }
    private void layoutHiddenCards() {
        hiddenSlots.clear();hiddenOrder.clear();hiddenHover=-1;shuffleAt=System.nanoTime();
        int total=view.players().get(stealTarget).cardCount();
        for(int i=0;i<total;i++)hiddenOrder.add(i);
        if(total>1)Collections.shuffle(hiddenOrder,stealShuffleRandom);
        if(total>1 && java.util.stream.IntStream.range(0,total).allMatch(i->hiddenOrder.get(i)==i))Collections.rotate(hiddenOrder,1);
        int cols=Math.min(12,total),rows=(total+cols-1)/cols;
        int h=Math.min(110,(240-(rows-1)*8)/rows),w=h*70/100,gap=8;
        for(int i=0;i<total;i++) {
            int rowCount=Math.min(cols,total-(i/cols)*cols);
            int x=(1180-rowCount*(w+gap)+gap)/2+(i%cols)*(w+gap);
            int top=245+(240-(rows*h+(rows-1)*8))/2;
            hiddenSlots.add(new Rectangle(x,top+(i/cols)*(h+8),w,h));
        }
    }
    void beginAction(int actor,PartyGame.Move move,int hiddenIndex) {
        if(busy() || !game.view(actor).legalMoves().contains(move))return;
        beforeAction=view;afterAction=null;pending=move;pendingActor=actor;revealed=null;
        selectedIndex=hiddenIndex;
        if(move.card()==PartyCard.STEAL && selectedIndex<0)selectedIndex=decisions.nextInt(view.players().get(move.target()).cardCount());
        if(move.card()!=PartyCard.STEAL || actor!=0)selectedSlot=null;
        if(move.card()==PartyCard.STEAL && actor!=0 && move.target()==0) {
            stealTarget=move.target();layoutHiddenCards();
            selectedSlot=new Rectangle(hiddenSlots.get(hiddenOrder.indexOf(selectedIndex)));
        }
        targeting=null;hover=null;
        playOrigin=actor==0 && cards.containsKey(move.card())?new Point(cards.get(move.card()).x+cards.get(move.card()).width/2,630):center(actor);
        if(move.isEndTurn()) {
            game.apply(actor,move);view=afterAction=game.view(0);event=game.event();
            resultMessage=event.kind().equals("EXPLODE")?PartyActionText.result(beforeAction,afterAction,null,event,event.card()):name(actor)+" ENDED THEIR TURN";addRecent(resultMessage);
            for(int id:event.skipped())addRecent(PartyActionText.possessive(view,id)+" turn was skipped");
            phase=Phase.TURN;phaseAt=turnAt=System.nanoTime();
            if(event.kind().equals("EXPLODE")) {
                view=beforeAction;pending=null;phase=Phase.EFFECT;eventAt=phaseAt;
                startExplosionParticles(actor);
            }
        } else {phase=Phase.ANNOUNCE;phaseAt=System.nanoTime();}
        repaint();
    }
    private void addRecent(String text) {
        recent.addLast(text);while(recent.size()>4)recent.removeFirst();
    }
    private long duration() {
        return switch(phase) {
            case ANNOUNCE -> pending!=null && pending.card()==PartyCard.STEAL && pendingActor!=0 && pending.target()==0 && hiddenSlots.size()>1?1500:550;
            case EFFECT -> returningBomb()?1700:exploding()?1200:pending!=null && pending.card()==PartyCard.STEAL?2800:pending!=null && (pending.card()==PartyCard.SWAP || pending.card()==PartyCard.REPOSITION)?1600:pending!=null && (pending.isDraw() || pending.card()==PartyCard.PICK_PLAYER)?1800:1000;
            case RESULT -> 200;
            case TURN -> 200;
            default -> 0;
        };
    }
    private void commitAction(long now) {
        game.apply(pendingActor,pending,selectedIndex);
        afterAction=game.view(0);event=game.event();revealed=game.revealedCard(0);eventAt=now;
        resultMessage=PartyActionText.result(beforeAction,afterAction,pending,event,revealed);
        if(pending.card()!=null){lastPlayed=pending.card();addRecent(name(pendingActor)+" used "+pending.card().title);}
        phase=Phase.EFFECT;phaseAt=now;
        particles.clear();
        if(!reduced){Point p=center(PartyActionText.target(beforeAction,pendingActor,pending));particles.burst(p.x,p.y,0,22,UiStyle.GOLD,Motion.Shape.STAR);}
    }
    /** One phase per tick: stalled frames never collapse several visible actions into one. */
    void advancePresentation(long now) {
        if(phase==Phase.IDLE || now-phaseAt<duration()*1_000_000L)return;
        switch(phase) {
            case ANNOUNCE -> commitAction(now);
            case EFFECT -> {
                priorHandX.clear();priorHandX.putAll(displayedHandX);view=afterAction;
                if(event.kind().equals("NINE_LIVES"))lastPlayed=PartyCard.NINE_LIVES;
                addRecent(resultMessage);phase=Phase.RESULT;phaseAt=now;stealTarget=-1;selectedSlot=null;
            }
            case RESULT -> {
                boolean changed=beforeAction.turnNumber()!=view.turnNumber() || beforeAction.actor()!=view.actor() || beforeAction.bombOwner()!=view.bombOwner();
                if(!view.over() && changed) {
                    phase=Phase.TURN;phaseAt=now;turnAt=now;
                    for(int id:event.skipped())addRecent(PartyActionText.possessive(view,id)+" turn was skipped");
                    addRecent(turnLabel());
                } else finishPresentation(now);
            }
            case TURN -> finishPresentation(now);
            default -> { }
        }
        repaint();
    }
    private void finishPresentation(long now) {
        phase=Phase.IDLE;pending=null;beforeAction=afterAction=null;selectedIndex=-1;
        previousActor=view.actor();
        boolean aiCanEnd=view.actor()!=0 && game.view(view.actor()).legalMoves().contains(PartyGame.Move.endTurn());
        aiAt=now+(aiCanEnd?150_000_000L:1200_000_000L);lastTick=now;repaint();
    }
    private String name(int id){return PartyActionText.name(view,id);}
    private String turnLabel() {
        if(view.bombOwner()>=0)return name(view.actor())+" - DEFEND NOW!";
        return (view.current()==0?"YOUR TURN":name(view.current())+"'S TURN");
    }
    private String drawLabel() { return view.drawSource()>=0 && view.drawsLeft()>0?"DRAW "+(view.drawsTotal()-view.drawsLeft()+1)+" / "+view.drawsTotal():view.drawsLeft()==0?"DRAW AGAIN":"DRAW"; }
    private String turnHint() {
        if(view.bombOwner()>=0 && game.view(view.actor()).legalMoves().contains(PartyGame.Move.endTurn()))
            return name(view.actor())+" HAS NO DEFENSE - END TURN TO EXPLODE NOW";
        if(view.bombOwner()>=0)return view.turnEndsAfterBomb()?"DEFEND NOW - THIS ROUND ENDS AFTER THE BOMB":name(view.actor())+" MUST DEFEND";
        if(view.drawSource()>=0 && view.drawsLeft()>0)return "DOUBLE TROUBLE: "+drawLabel()+" REQUIRED";
        if(view.drawsLeft()>0)return name(view.current())+" MUST DRAW AT LEAST ONE CARD / OR PLAY SKIP";
        return view.current()==0?"PLAY CARDS / DRAW AGAIN / END TURN":name(view.current())+" CAN PLAY, DRAW OR END TURN";
    }
    private void sync() {
        view=game.view(0);event=game.event();eventAt=System.nanoTime();
        if(view.actor()!=previousActor){previousActor=view.actor();turnAt=eventAt;}
        repaint();
    }
    private void tick() {
        if (!running || game == null) return;
        long now=System.nanoTime(),elapsed=Math.max(0,(now-lastTick)/1_000_000L);lastTick=now;
        if(count>2)directionMotion.advance(elapsed/1000.0,shownDirection(),!reduced && !view.over());
        // The timer must keep painting between phase boundaries, even while input and the fuse pause.
        if(busy()){advancePresentation(now);repaint();return;}
        // Presentation and selections pause the fuse, preserving a full reaction window.
        if(targeting!=null || stealTarget>=0){repaint();return;}
        var before=view;long revision=game.event().revision();game.advanceTime(elapsed);
        if(game.event().revision()!=revision) {
            beforeAction=before;afterAction=game.view(0);event=game.event();pending=null;
            pendingActor=event.actor();revealed=event.card();eventAt=phaseAt=now;
            if(event.kind().equals("NINE_LIVES")) {
                playOrigin=pendingActor==0 && cards.containsKey(PartyCard.NINE_LIVES)
                        ?new Point(cards.get(PartyCard.NINE_LIVES).x+cards.get(PartyCard.NINE_LIVES).width/2,630):handDestination(pendingActor);
                addRecent(name(pendingActor)+" automatically used Nine Lives");particles.clear();
            }
            resultMessage=PartyActionText.result(beforeAction,afterAction,null,event,revealed);phase=Phase.EFFECT;
            if(event.kind().equals("EXPLODE"))startExplosionParticles(event.actor());
            repaint();return;
        }
        // Ordinary idle frames cannot change the rules. Only a running fuse needs a fresh snapshot.
        if(view.bombOwner()>=0)view=game.view(0);
        if (!view.over() && view.actor() != 0 && now >= aiAt) {
            var move = BombCatAI.choosePartyAction(game.view(view.actor()), decisions);
            if (move != null)beginAction(view.actor(),move,-1);
            else aiAt=now+100_000_000L;
        }
        repaint();
    }
    private Point center(int id) {
        if (id == 0) return new Point(590, 425);
        if (count == 2) return new Point(590,115);
        if (count == 3) return id == 1 ? new Point(300, 130) : new Point(880, 130);
        if (count == 4) return switch (id) { case 1 -> new Point(195, 255); case 2 -> new Point(590, 115); default -> new Point(985, 255); };
        return switch (id) { case 1 -> new Point(170, 260); case 2 -> new Point(405, 112); case 3 -> new Point(775, 112); default -> new Point(1010, 260); };
    }
    private Rectangle seatRect(int id) { Point p = center(id); return new Rectangle(p.x - 102, p.y - 52, 204, 135); }
    int shownDirection() {return phase==Phase.EFFECT && afterAction!=null?afterAction.direction():view.direction();}
    @Override protected void paintComponent(Graphics graphics) {
        if (view == null) {super.paintComponent(graphics);return;}
        Graphics2D g = (Graphics2D) graphics.create(); g.scale(getWidth()/1180.0, getHeight()/760.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        paintBackdrop(g);
        double age = (System.nanoTime() - eventAt)/1_000_000_000.0;
        if(count>2)directionMotion.paintHeader(g,shownDirection());
        if(count>2)directionMotion.paintRim(g,shownDirection());
        if(lastPlayed!=null)CardView.paint(g,lastPlayed,622,218,96,138,true);
        paintRisk(g);
        if (view.prediction() != null) {
            CardView.paint(g, view.prediction(), 775, 233, 73, 105, true);
            textCentered(g, "YOUR PEEK", 811, 359, 12, UiStyle.LILAC);
        }
        for (var seat : view.players()) paintSeat(g, seat);
        if (view.bombOwner() >= 0 && !exploding() && !returningBomb()) paintBomb(g);
        else if (!view.over() && !busy()) paintTurn(g);
        if (targeting == null && stealTarget<0) button(g, drawRect, view.bombOwner() >= 0 ? view.bombOwner()==0?"DEFEND NOW!":"WATCH THE FUSE" : drawLabel(), inputReady() && view.legalMoves().contains(PartyGame.Move.draw()));
        if(targeting==null && stealTarget<0)button(g,endRect,"END TURN",inputReady() && view.legalMoves().contains(PartyGame.Move.endTurn()));
        paintHand(g);
        paintRecent(g);
        if(inputReady())textCentered(g,turnHint(),735,560,14,UiStyle.GOLD);
        String help = !view.players().get(0).alive() ? "You're out. Enjoy the chaos — or start a new party from the menu." : "Draw at least one card before END TURN. Skip ends your turn without drawing.";
        textCentered(g, help, 590, 735, 13, UiStyle.INK);
        if(hover!=null&&targeting==null&&stealTarget<0&&!busy()&&!view.over()) {
            PixelArt.box(g,221,449,738,92,UiStyle.SHADOW,UiStyle.GOLD);
            textCentered(g,hover.title.toUpperCase(),590,474,18,UiStyle.GOLD);
            GameScreen.paragraph(g,hover.description,242,498,695,14,UiStyle.INK);
        }
        if (!reduced && phase==Phase.EFFECT) particles.paint(g,(System.nanoTime()-phaseAt)/1e9);
        if (targeting != null) {
            g.setColor(new Color(12, 13, 28, 185)); g.fillRect(0, 57, 1180, 650);
            for (var seat : view.players()) if (view.legalMoves().contains(new PartyGame.Move(targeting, seat.id()))) paintSeat(g, seat);
            PixelArt.box(g, 302, 254, 576, 65, UiStyle.SHADOW, UiStyle.LINE);
            textCentered(g,"YOU USED "+targeting.title.toUpperCase(),590,235,20,UiStyle.GOLD);
            textCentered(g, "Choose a cat to " + (targeting == PartyCard.SWAP ? "swap hands with" : targeting == PartyCard.STEAL ? "steal from" : "draw immediately"), 590, 292, 20, UiStyle.GOLD);
            button(g, cancelRect, "CANCEL / ESC", true);
        }
        boolean privateSteal=stealTarget>=0 && (phase==Phase.IDLE || phase==Phase.ANNOUNCE);
        if(privateSteal) {
            double selectionAge=phase==Phase.IDLE?(System.nanoTime()-shuffleAt)/1e9:phaseAge();
            if(!reduced && selectionAge<.55)paintStealTarget(g,phase==Phase.IDLE?0:pendingActor,stealTarget,selectionAge);
            else paintHiddenSelection(g);
        }
        if(busy() && !privateSteal){paintActionStage(g);}
        if(returningBomb())paintBombReturn(g,phaseAge());
        if(!busy() && !resultMessage.isEmpty() && !view.over())tableNotice(g,resultMessage,UiStyle.GOLD);
        if (view.over() && !busy()) paintWinner(g,age);
        g.dispose();
    }
    private void paintSeat(Graphics2D g, PartyGame.Seat seat) {
        g=(Graphics2D)g.create();
        applyCountdownShake(g,seat.id());
        if(!reduced && exploding() && event.actor()==seat.id()) {
            double age=phaseAge();
            g.translate(Motion.shake(age,0,.55,9,0),Motion.shake(age,0,.55,4,1.3));
        }
        Point p = center(seat.id()); Rectangle r = seatRect(seat.id());
        boolean target = targeting != null && view.legalMoves().contains(new PartyGame.Move(targeting, seat.id()));
        boolean active = seat.alive() && view.actor() == seat.id() && !view.over();
        if(active && view.bombOwner()!=seat.id()) {
            int glow=reduced?28:28+(int)(14*Math.sin(System.nanoTime()/220_000_000.0));
            g.setColor(new Color(0,255,255,glow));g.fillRect(r.x-9,r.y-7,r.width+18,r.height+14);
            g.setColor(new Color(0,255,255,25));g.fillOval(r.x-24,r.y+90,r.width+48,55);
        }
        PixelArt.box(g, r.x, r.y, r.width, r.height, UiStyle.PANEL, target ? UiStyle.GOLD : active && view.bombOwner()!=seat.id() ? Color.CYAN : UiStyle.LINE);
        PixelArt.Mood mood = !seat.alive() ? PixelArt.Mood.DEFEATED : view.over() && view.winner() == seat.id() ? PixelArt.Mood.CELEBRATING : view.bombOwner() == seat.id() ? view.bombMillis() < 1700 ? PixelArt.Mood.SHOCKED : PixelArt.Mood.WORRIED : active ? PixelArt.Mood.THINKING : PixelArt.Mood.CALM;
        double reactionAge=(System.nanoTime()-eventAt)/1e9;
        if(seat.alive()&&!view.over()&&view.bombOwner()!=seat.id()) {
            if(view.bombRisk()>=25)mood=PixelArt.Mood.WORRIED;
            if(event!=null&&reactionAge<1.1) {
                if((event.kind().equals("DRAW")||event.kind().equals("KIT")||event.kind().equals("NINE_LIVES"))&&event.actor()==seat.id())mood=PixelArt.Mood.RELIEVED;
                if(event.kind().equals("STEAL")) {if(event.target()==seat.id())mood=PixelArt.Mood.ANGRY;if(event.actor()==seat.id())mood=PixelArt.Mood.HAPPY;}
                if(event.kind().equals("SWAP")&&(event.actor()==seat.id()||event.target()==seat.id()))mood=PixelArt.Mood.THINKING;
            }
        }
        long phase = System.nanoTime()/1_000_000L + seat.id()*830L;
        int bob = !reduced && seat.alive() ? (int)(Math.sin(phase/380.0)*2) : 0;
        CatArt.paint(g, p.x-88, p.y-20+bob, 3, seat.look(), mood, seat.statuses().contains(PartyGame.Status.CATNAP) || !reduced && phase%4100<140);
        text(g, seat.name(), p.x+1, p.y-20, 17, UiStyle.INK);
        int shownCount=seat.cardCount();
        if(phase()==Phase.EFFECT && pending==null && event.kind().equals("NINE_LIVES") && seat.id()==event.actor())shownCount--;
        if((phase()==Phase.ANNOUNCE || phase()==Phase.EFFECT) && pending!=null && pending.card()!=null && seat.id()==pendingActor)shownCount--;
        text(g, seat.alive() ? shownCount+(shownCount==1?" card":" cards") : "ELIMINATED", p.x+1, p.y+3, seat.alive()?14:11, seat.alive()?UiStyle.INK:UiStyle.CORAL);
        if (seat.id() != 0 && seat.alive()) for (int i=0;i<Math.min(5,shownCount);i++) CardView.back(g,p.x+4+i*14,p.y+12,23,32);
        String status = seat.statuses().contains(PartyGame.Status.BOMB) ? "! BOMB !" : seat.statuses().contains(PartyGame.Status.CATNAP) ? "Zzz · SKIP" : seat.statuses().contains(PartyGame.Status.DRAW_TWO) ? "x2 NEXT DRAW" : active && view.drawsLeft()==2 ? "x2 DRAW NOW" : active ? "PLAYING" : "";
        if (seat.statuses().contains(PartyGame.Status.CATNAP) && seat.statuses().contains(PartyGame.Status.DRAW_TWO)) status = "Zzz / x2 AFTER NAP";
        if(view.bombOwner()!=seat.id())textCentered(g, status, p.x, p.y+65, 12, active?Color.CYAN:UiStyle.GOLD);
        if(!seat.alive()){g.setColor(new Color(15,17,32,85));g.fillRect(r.x+4,r.y+4,r.width-8,r.height-8);}
        g.dispose();
    }
    private void paintHand(Graphics2D g) {
        cards.clear(); var counts = new EnumMap<PartyCard,Integer>(PartyCard.class);
        var visibleHand=new ArrayList<>(view.hand());
        if(phase==Phase.EFFECT && pending==null && event.kind().equals("NINE_LIVES") && event.actor()==0)visibleHand.remove(PartyCard.NINE_LIVES);
        if((phase==Phase.ANNOUNCE || phase==Phase.EFFECT) && pending!=null) {
            if(pendingActor==0 && pending.card()!=null)visibleHand.remove(pending.card());
            if(phase==Phase.EFFECT && pending.card()==PartyCard.STEAL && pending.target()==0 && phaseAge()>.25)visibleHand.remove(revealed);
            if(phase==Phase.EFFECT && pending.card()==PartyCard.SWAP && (pendingActor==0 || pending.target()==0) && phaseAge()>.15)visibleHand.clear();
        }
        for (var c : visibleHand) counts.merge(c,1,Integer::sum);
        int width=Math.min(88,840/Math.max(1,counts.size())-7),gap=7,x=310+(840-counts.size()*(width+gap)+gap)/2;
        double movement=reduced?1:Motion.out((System.nanoTime()-eventAt)/280_000_000.0);
        for (var card : PartyArt.HAND_ORDER) {
            Integer amount=counts.get(card);if(amount==null)continue;
            boolean legal = inputReady() && targeting==null && stealTarget<0 && view.legalMoves().stream().anyMatch(m -> m.card() == card);
            int y=570-(hover==card && !reduced ? 13 : 0);
            int animatedX=(int)Motion.mix(priorHandX.getOrDefault(card,x),x,movement);
            int grow=hover==card&&!reduced?6:0;
            CardView.paint(g,card,animatedX-grow/2,y,width+grow,(width+grow)*158/110,legal || busy());
            if(hover==card){g.setColor(UiStyle.GOLD);g.drawRect(animatedX-grow/2-2,y-2,width+grow+4,130+grow);}
            cards.put(card,new Rectangle(animatedX-grow/2,y,width+grow,570-y+(width+grow)*158/110));
            displayedHandX.put(card,animatedX);
            textCentered(g,"x"+amount,animatedX+width/2,715,12,UiStyle.INK); x+=width+gap;
        }
    }
    private void paintRisk(Graphics2D g) {
        double risk=view.bombRisk();Color danger=risk<10?UiStyle.MINT:risk<25?UiStyle.GOLD:UiStyle.CORAL;
        PixelArt.box(g,308,228,168,109,UiStyle.PANEL,danger);
        if(!reduced&&risk>=25){int alpha=20+(int)(16*Math.sin(System.nanoTime()/220_000_000.0));g.setColor(new Color(danger.getRed(),danger.getGreen(),danger.getBlue(),alpha));g.fillRect(312,232,160,101);}
        textCentered(g,view.deckSize()+" CARDS LEFT",392,250,15,UiStyle.INK);
        textCentered(g,view.bombsRemaining()+" BOMBCATS",392,273,15,UiStyle.INK);
        textCentered(g,String.format(Locale.ROOT,"RISK %.1f%%",risk),392,305,20,danger);
        g.setColor(UiStyle.LINE);g.fillRect(318,318,145,5);g.setColor(danger);g.fillRect(318,318,(int)(145*risk/100),5);
    }
    String riskText() {return String.format(Locale.ROOT,"%d cards / %d BombCats / %.1f%%",view.deckSize(),view.bombsRemaining(),view.bombRisk());}
    private void paintTurn(Graphics2D g) {
        var rim=(Graphics2D)g.create();
        rim.translate(875,468);rim.rotate(-.27);
        textCentered(rim,view.current()==0?"YOUR TURN":name(view.current())+"'S TURN",0,0,13,UiStyle.MUTED);
        rim.dispose();
    }
    private void paintWinner(Graphics2D g,double age) {
        g.setColor(new Color(12,13,28,185));g.fillRect(0,64,1180,696);
        PixelArt.box(g,270,108,640,520,UiStyle.PANEL,UiStyle.GOLD);
        PixelArt.centeredWord(g,"WINNER",590,151,5,UiStyle.GOLD);
        var winner=view.players().get(view.winner());textCentered(g,winner.name(),590,233,34,UiStyle.INK);
        int bob=reduced?0:(int)(Math.sin(age*5)*5);
        CatArt.paint(g,478,322+bob,8,winner.look(),PixelArt.Mood.CELEBRATING,false);
        textCentered(g,"Last cat standing. Keep those whiskers.",590,527,17,UiStyle.MUTED);
        button(g,restartRect,"PLAY AGAIN",true);button(g,resultMenuRect,"MAIN MENU",true);
        if(!reduced)for(int i=0;i<24;i++){
            int px=295+(i*83)%570,py=135+(int)((i*47+age*45)%370);
            PixelArt.star(g,px,py,1+i%2,i%2==0?UiStyle.GOLD:UiStyle.MINT);
        }
    }
    private void paintBomb(Graphics2D g) {
        g=(Graphics2D)g.create();
        applyCountdownShake(g,view.bombOwner());
        Rectangle r=seatRect(view.bombOwner());
        Color color=new Color(255,65,75);
        Graphics2D frame=(Graphics2D)g.create();
        frame.setColor(color);frame.setStroke(new BasicStroke(4,BasicStroke.CAP_BUTT,BasicStroke.JOIN_MITER));
        double x=r.x-3,y=r.y-3,w=r.width+6,h=r.height+6;
        double perimeter=2*(w+h);
        double consumed=perimeter*(1-Math.max(0,Math.min(1,view.bombMillis()/(double)PartyGame.BOMB_DURATION_MILLIS)));
        double[][] corners={{x+w/2,y},{x+w,y},{x+w,y+h},{x,y+h},{x,y},{x+w/2,y}};
        double offset=0;
        for(int i=0;i<corners.length-1;i++) {
            double length=Math.abs(corners[i+1][0]-corners[i][0])+Math.abs(corners[i+1][1]-corners[i][1]);
            if(consumed<offset+length) {
                double start=Math.max(0,(consumed-offset)/length);
                frame.draw(new java.awt.geom.Line2D.Double(
                        corners[i][0]+(corners[i+1][0]-corners[i][0])*start,
                        corners[i][1]+(corners[i+1][1]-corners[i][1])*start,
                        corners[i+1][0],corners[i+1][1]));
            }
            offset+=length;
        }
        frame.dispose();
        paintBombIcon(g,r,System.nanoTime()/1e9);
        textCentered(g,"BOMB "+((view.bombMillis()+999)/1000)+"s  PASS "+view.passes(),r.x+r.width/2,r.y+r.height-14,16,color);
        g.dispose();
    }
    private void paintBackdrop(Graphics2D g) {
        // Cache at device resolution so text stays crisp after a resize or a DPI change.
        int width=Math.max(1,(int)Math.ceil(1180*g.getTransform().getScaleX()));
        int height=Math.max(1,(int)Math.ceil(760*g.getTransform().getScaleY()));
        // Bound the one retained background to 32 MiB even on very large displays.
        double limit=Math.min(1,Math.sqrt(8_000_000.0/((double)width*height)));
        width=Math.max(1,(int)(width*limit));height=Math.max(1,(int)(height*limit));
        if(backdrop==null || backdrop.getWidth()!=width || backdrop.getHeight()!=height || backdropCount!=count) {
            backdrop=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);backdropCount=count;
            var bg=backdrop.createGraphics();bg.scale(width/1180.0,height/760.0);
            bg.setColor(UiStyle.BACKGROUND);bg.fillRect(0,0,1180,760);
            bg.setColor(UiStyle.PANEL);bg.fillRect(0,0,1180,56);
            text(bg,"BOMB CAT / "+(count==2?"SOLO":"MIDNIGHT PARTY"),24,36,20,UiStyle.GOLD);
            text(bg,count+" CATS",505,35,15,UiStyle.MUTED);button(bg,menuRect,"MAIN MENU",true);
            bg.setColor(UiStyle.SHADOW);bg.fillOval(76,91,1028,405);
            bg.setColor(UiStyle.FELT);bg.fillOval(87,84,1006,405);
            bg.setColor(UiStyle.FELT_LIGHT);bg.drawOval(107,102,966,368);
            for(int i=0;i<22;i++)PixelArt.star(bg,117+i*43,470+(i%3)*4,1,UiStyle.LINE);
            CardView.back(bg,deckRect.x,deckRect.y,deckRect.width,deckRect.height);
            textCentered(bg,"DRAW PILE",537,363,12,UiStyle.MUTED);
            bg.setColor(UiStyle.FELT_LIGHT);bg.drawRect(621,217,98,141);
            textCentered(bg,"PLAYED",670,368,12,UiStyle.MUTED);bg.dispose();
        }
        g.drawImage(backdrop,0,0,1180,760,null);
    }
    private void applyCountdownShake(Graphics2D g,int player) {
        if(!reduced && !exploding() && !returningBomb() && player==view.bombOwner() && view.bombMillis()<=5000) {
            double strength=1+(5000-view.bombMillis())/875.0;
            g.translate(Math.sin(view.bombMillis()*.05)*strength,Math.cos(view.bombMillis()*.07)*strength*.4);
        }
    }
    private void paintBombIcon(Graphics2D source,Rectangle seat,double seconds) {
        var g=(Graphics2D)source.create();
        g.clipRect(seat.x+4,seat.y+4,seat.width-8,seat.height-8);
        double urgency=Motion.clamp(1-view.bombMillis()/5000.0);
        double beat=seconds*(5+urgency*15);
        double bob=reduced?0:Math.sin(beat)*1.5;
        double shake=reduced?0:Math.sin(seconds*43)*urgency*1.5;
        double tilt=reduced?0:Math.sin(beat*.8)*(.07+urgency*.10);
        double pulse=reduced?1:1+(.025+urgency*.035)*Math.sin(beat);
        g.translate(seat.x+seat.width-23+shake,seat.y+24+bob);
        g.rotate(tilt);g.scale(pulse,pulse);
        DetailedCardArt.paint(g,CardType.BOMBCAT,-15,-15,30);
        if(!reduced) {
            // Small, transparent sparks lift away from the fuse; no badge background.
            for(int i=0;i<3;i++) {
                double life=(seconds*(2+urgency*3)+i/3.0)%1;
                g.setColor(new Color(255,210-i*24,90,(int)(220*(1-life))));
                int sx=(int)(2+(i-1)*7*life),sy=(int)(-9-life*9);
                g.fillRect(sx,sy,2,2);
            }
        }
        g.dispose();
    }
    private boolean returningBomb() {
        return phase==Phase.EFFECT && event!=null && (event.kind().equals("KIT") || event.kind().equals("NINE_LIVES"));
    }
    private void paintBombReturn(Graphics2D source,double age) {
        if(age<.55)return; // Let the saving card be shown first.
        Rectangle owner=seatRect(beforeAction.bombOwner());
        double travel=reduced?1:Motion.smooth((age-.7)/.8);
        double appear=reduced?1:Motion.out((age-.55)/.2);
        double x=Motion.mix(owner.x+owner.width-23,deckRect.getCenterX(),travel);
        double y=Motion.mix(owner.y+24,deckRect.getCenterY()+8,travel)-Math.sin(travel*Math.PI)*42;
        double flip=reduced?-1:1-2*Motion.smooth((travel-.28)/.35);
        var g=(Graphics2D)source.create();
        g.setComposite(AlphaComposite.SrcOver.derive((float)appear));
        CardMotion.paint(g,PartyCard.BOMBCAT,x,y,Motion.mix(.55,.7,travel),-.12*Math.sin(travel*Math.PI),flip);
        // The existing stack covers the returning card as it slides underneath.
        if(travel>.72)CardView.back(g,deckRect.x,deckRect.y,deckRect.width,deckRect.height);
        textCentered(g,"BOMB RETURNED TO BOTTOM",537,205,12,UiStyle.MINT);
        g.dispose();
    }
    private boolean exploding() {return phase==Phase.EFFECT && pending==null && event!=null && event.kind().equals("EXPLODE");}
    private void startExplosionParticles(int actor) {
        particles.clear();
    }
    private void paintExplosion(Graphics2D source,double age) {
        Rectangle seat=seatRect(event.actor());
        Point p=new Point(seat.x+seat.width-23,seat.y+24);
        var g=(Graphics2D)source.create();
        g.clipRect(0,57,1180,490);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        double t=reduced?.65:age;
        // Fixed variations keep the plume coherent between frames.
        double smoke=Motion.clamp((t-.08)/.24)*(1-Motion.clamp((t-.65)/.55));
        for(int i=0;i<15;i++) {
            double angle=i*2.399963;
            double spread=(15+i%5*6)*Motion.out(t/.8);
            double x=p.x+Math.cos(angle)*spread+Math.sin(i*1.7)*t*11;
            double y=p.y+Math.sin(angle)*spread*.55-t*(23+i%4*9);
            float radius=(float)(16+i%4*5+t*18);
            int shade=45+i%5*7;
            BlastSprite.paint(g,x,y,radius,new Color(shade+7,shade+3,shade,170),
                    new Color(48,43,42,95),smoke);
        }
        if(!reduced) {
            double fire=1-Motion.clamp(t/.58);
            if(fire>0) {
                for(int i=0;i<12;i++) {
                    double angle=i*2.399963;
                    double travel=(12+i%4*8)*Motion.out(t/.26);
                    double x=p.x+Math.cos(angle)*travel;
                    double y=p.y+Math.sin(angle)*travel*.8-t*20;
                    float radius=(float)(9+(16+i%3*4)*Motion.out(t/.12));
                    BlastSprite.paint(g,x,y,radius,
                            new Color(255,208+i%3*14,105,245),
                            new Color(227,65+i%4*12,15,180),fire);
                }
                double flash=1-Motion.clamp(t/.17);
                if(flash>0)BlastSprite.paint(g,p.x,p.y,(float)(22+35*Motion.out(t/.15)),
                        new Color(255,249,217,240),new Color(255,166,62,110),flash);
            }
            for(int i=0;i<26;i++) {
                double life=.4+i%6*.10;
                if(t>life)continue;
                double angle=i*2.399963,speed=65+i%7*17;
                double x=p.x+Math.cos(angle)*speed*t;
                double y=p.y+Math.sin(angle)*speed*t-24*t+85*t*t;
                double fade=1-t/life;
                g.setColor(i%4==0?new Color(58,43,36,(int)(220*fade)):
                        new Color(255,150+i%3*30,54,(int)(245*fade)));
                g.setStroke(new BasicStroke(i%4==0?3:1.5f));
                g.draw(new java.awt.geom.Line2D.Double(x,y,x-Math.cos(angle)*5*fade,y-Math.sin(angle)*5*fade));
            }
        }
        g.dispose();
    }
    private double phaseAge(){return (System.nanoTime()-phaseAt)/1e9;}
    private void paintRecent(Graphics2D g) {
        PixelArt.box(g,18,550,273,170,UiStyle.PANEL,UiStyle.LINE);
        text(g,"WHAT JUST HAPPENED",30,571,14,UiStyle.GOLD);
        int y=592;
        for(String line:recent){y=GameScreen.paragraph(g,line,30,y,248,11,UiStyle.INK)+8;}
    }
    private boolean stealShuffling() {
        return stealTarget>=0 && phase==Phase.IDLE && !reduced && System.nanoTime()-shuffleAt<(hiddenSlots.size()>1?1450_000_000L:550_000_000L);
    }
    private void paintHiddenSelection(Graphics2D g) {
        boolean ai=busy() && pendingActor!=0;
        double progress=reduced || hiddenSlots.size()==1?1:Motion.clamp(((ai?phaseAge():(System.nanoTime()-shuffleAt)/1e9)-.55)/.9);
        boolean shuffling=progress<1 && (ai || !busy());
        g.setColor(new Color(12,13,28,220));g.fillRect(0,57,1180,674);
        PixelArt.box(g,78,169,1024,375,UiStyle.PANEL,UiStyle.LINE);
        CardView.paint(g,PartyCard.STEAL,96,183,36,52,true);
        textCentered(g,(ai?name(pendingActor):"YOU")+" · STEAL FROM "+name(stealTarget),590,203,21,UiStyle.GOLD);
        textCentered(g,shuffling?"SHUFFLING…":busy()?"CARD SELECTED":hiddenSlots.size()+" HIDDEN CARDS · PICK ONE",590,229,14,UiStyle.MUTED);
        for(int i=0;i<hiddenSlots.size();i++) {
            Rectangle r=hiddenSlots.get(i);
            double x=r.x,y=r.y;
            if(shuffling) {
                Rectangle from=hiddenSlots.get(hiddenOrder.get(i));
                double gather=Motion.smooth(progress/.28),deal=Motion.smooth((progress-.6)/.4);
                double mix=Math.sin(Math.PI*Motion.clamp((progress-.28)/.32));
                double stackX=590-r.width/2.0+((i%2)*2-1)*mix*68;
                double stackY=350-r.height/2.0+Math.sin(i*2.4+progress*16)*mix*12;
                x=Motion.mix(Motion.mix(from.x,stackX,gather),r.x,deal);
                y=Motion.mix(Motion.mix(from.y,stackY,gather),r.y,deal);
            }
            CardView.back(g,(int)x,(int)y,r.width,r.height);
            if(!shuffling && ((busy() && r.equals(selectedSlot)) || (!busy() && i==hiddenHover))) {
                g.setColor(UiStyle.GOLD);g.setStroke(new BasicStroke(3));g.drawRect(r.x-3,r.y-3,r.width+6,r.height+6);
            }
        }
        if(!busy())button(g,cancelRect,"CANCEL / ESC",true);
        else textCentered(g,shuffling?"MIXING THE HIDDEN HAND":"SELECTED · TAKING THIS CARD",590,520,14,UiStyle.GOLD);
    }
    private void tableNotice(Graphics2D g,String message,Color color) {
        // The recent-action feed carries these messages without covering the table.
    }
    private void glowCard(Graphics2D g,Color color) {
        for(int i=3;i>0;i--){g.setColor(new Color(color.getRed(),color.getGreen(),color.getBlue(),16));g.fillRoundRect(616-i*4,212-i*4,108+i*8,151+i*8,18,18);}
    }
    private void paintActionStage(Graphics2D g) {
        double age=phaseAge();
        if(phase==Phase.TURN) {
            tableNotice(g,turnLabel(),UiStyle.MINT);
            String skipped=event.skipped().stream().map(id->PartyActionText.possessive(view,id)+" TURN SKIPPED").collect(java.util.stream.Collectors.joining(" / "));
            textCentered(g,skipped.isEmpty()?turnHint():skipped,735,560,15,UiStyle.GOLD);return;
        }
        if(phase==Phase.RESULT) {
            tableNotice(g,resultMessage,UiStyle.GOLD);
            textCentered(g,turnHint(),735,560,14,UiStyle.INK);return;
        }
        if(pending==null) {
            if(exploding()){paintExplosion(g,age);return;}
            if(event.kind().equals("NINE_LIVES")) {
                double t=reduced?1:Motion.out(age/.65);
                CardMotion.paint(g,PartyCard.NINE_LIVES,Motion.mix(playOrigin.x,670,t),Motion.mix(playOrigin.y,287,t),Motion.mix(.65,96.0/110,t),0,1);
                textCentered(g,name(event.actor())+" - NINE LIVES SAVED!",735,560,14,UiStyle.MINT);
                return;
            }
            tableNotice(g,resultMessage,UiStyle.CORAL);
            if(event.card()!=null){glowCard(g,UiStyle.CORAL);CardMotion.paint(g,event.card(),670,285,.9,0,1);}
            return;
        }
        String heading=pending.isDraw()?name(pendingActor)+(pendingActor==0?" DRAW":" DRAWS")+(beforeAction.drawSource()>=0 && beforeAction.drawsLeft()>0?" "+(beforeAction.drawsTotal()-beforeAction.drawsLeft()+1)+" / 2":""):name(pendingActor)+(pendingActor==0?" PLAY ":" PLAYS ")+pending.card().title.toUpperCase();
        tableNotice(g,heading,UiStyle.GOLD);
        String reason=PartyActionText.reason(beforeAction,pendingActor,pending);
        int font=14;while(font>10 && g.getFontMetrics(UiStyle.font(font,true)).stringWidth(reason)>830)font--;
        if(!(phase==Phase.EFFECT && pending.card()==PartyCard.STEAL && revealed!=null && (reduced || age>=1.45)))
            textCentered(g,reason,735,560,font,UiStyle.INK);
        if(phase==Phase.ANNOUNCE) {
            if(pending.isDraw())return;
            if(pending.card()==PartyCard.STEAL){paintStealTarget(g,pendingActor,pending.target(),age);return;}
            double t=reduced?1:Motion.out(age/.5);
            double flip=pendingActor==0?1:age<.35?Motion.mix(-1,1,Motion.clamp(age/.35)):1;
            glowCard(g,PartyArt.color(pending.card()));
            CardMotion.paint(g,pending.card(),Motion.mix(playOrigin.x,670,t),Motion.mix(playOrigin.y,285,t),Motion.mix(.65,.9,t),(1-t)*-.16,flip);
            if(pending.card()==PartyCard.STEAL && pending.target()==0){g.setColor(UiStyle.GOLD);g.drawRect(307,566,846,141);}
            return;
        }
        if(pending.card()==PartyCard.STEAL){paintTheft(g,age);return;}
        if(pending.card()==PartyCard.SWAP){paintSwap(g,age);return;}
        if(pending.isDraw() || pending.card()==PartyCard.PICK_PLAYER){paintDraw(g,age);return;}
        int target=PartyActionText.target(beforeAction,pendingActor,pending);Point b=center(target);
        switch(pending.card()) {
            case CATNAP -> {PartyArt.icon(g,PartyCard.CATNAP,b.x-88,b.y-23,4);textCentered(g,"Zzz",b.x+55,b.y+62,18,UiStyle.GOLD);}
            case DOUBLE_TROUBLE -> textCentered(g,"DRAW TWO NEXT TURN",b.x,b.y+64,13,UiStyle.CORAL);
            case PASS_BOMB -> {Point a=center(pendingActor);double t=reduced?1:Motion.smooth(age/.8);CardMotion.paint(g,PartyCard.BOMBCAT,Motion.mix(a.x,b.x,t),Motion.mix(a.y,b.y,t)-Math.sin(t*Math.PI)*45,.55,t*.15,1);}
            case PREDICT -> {if(pendingActor==0 && afterAction.prediction()!=null){double flip=reduced?1:Motion.mix(-1,1,Motion.clamp(age/.45));CardMotion.paint(g,afterAction.prediction(),811,285,.66,0,flip);}}
            case SHUFFLE -> {if(!reduced)for(int i=0;i<3;i++)CardMotion.paint(g,(PartyCard)null,537+Math.sin(age*12+i)*18,285+i*4,.6,Math.sin(age*8+i)*.12,-1);}
            case REVERSE -> {g.setColor(UiStyle.GOLD);g.setStroke(new BasicStroke(3));g.drawArc(610,232,120,104,20,270);}
            case REPOSITION -> {
                double t=reduced?1:Motion.smooth(age/1.4);
                double lift=Math.sin(Math.PI*t);
                CardMotion.paint(g,(PartyCard)null,537+72*lift,283-20*lift,.55,-.12*lift,-1);
                if(t>.8)CardView.back(g,deckRect.x,deckRect.y,deckRect.width,deckRect.height);
            }
            case KIT -> {g.setColor(UiStyle.MINT);g.setStroke(new BasicStroke(4));int r=(int)(30+Motion.out(age)*45);g.drawOval(670-r,285-r,r*2,r*2);}
            default -> { }
        }
    }
    private Point handDestination(int id){return id==0?new Point(735,630):new Point(center(id).x+30,center(id).y+26);}
    private void paintDraw(Graphics2D g,double age) {
        int recipient=pending.isDraw()?pendingActor:pending.target();
        PartyCard face=afterAction.bombOwner()>=0?PartyCard.BOMBCAT:revealed;
        double enter=reduced?1:Motion.smooth(age/.4),leave=reduced?0:Motion.smooth((age-1.15)/.65);
        Point dest=handDestination(recipient);
        double x=Motion.mix(Motion.mix(537,670,enter),dest.x,leave),y=Motion.mix(Motion.mix(283,285,enter),dest.y,leave);
        double flip=face==null?-1:reduced?1:Motion.mix(-1,1,Motion.clamp((age-.3)/.35));
        CardMotion.paint(g,face,x,y,Motion.mix(.95,recipient==0?.7:.4,leave),(1-enter)*-.12,flip);
        if(age>.65 && face!=null)tableNotice(g,name(recipient)+" DREW "+face.title.toUpperCase(),face==PartyCard.BOMBCAT?UiStyle.CORAL:UiStyle.MINT);
    }
    private void paintTheft(Graphics2D g,double age) {
        if(pendingActor!=0 && pending.target()!=0) {
            Point from=handDestination(pending.target()),to=handDestination(pendingActor);
            double t=reduced?1:Motion.smooth(age/.85);
            CardMotion.paint(g,(PartyCard)null,Motion.mix(from.x,to.x,t),Motion.mix(from.y,to.y,t)-Math.sin(t*Math.PI)*35,.45,0,-1);
            return;
        }
        Point from=handDestination(pending.target());
        if(selectedSlot!=null)from=new Point(selectedSlot.x+selectedSlot.width/2,selectedSlot.y+selectedSlot.height/2);
        if(pending.target()==0 && selectedSlot!=null && age<.35){g.setColor(UiStyle.GOLD);g.setStroke(new BasicStroke(3));g.draw(selectedSlot);}
        double enter=reduced?1:Motion.smooth((age-.25)/.55),leave=reduced?0:Motion.smooth((age-2.15)/.65);
        Point dest=handDestination(pendingActor);
        double x=Motion.mix(Motion.mix(from.x,670,enter),dest.x,leave),y=Motion.mix(Motion.mix(from.y,285,enter),dest.y,leave);
        double flip=revealed==null?-1:reduced?1:-Math.cos(Math.PI*Motion.smooth((age-.8)/.65));
        CardMotion.paint(g,revealed,x,y,Motion.mix(.95,.55,leave),0,flip);
        if(revealed!=null && (reduced || age>=1.45)) {
            paintPrivateEye(g,785,272);
            text(g,"PRIVATE REVEAL",809,267,12,UiStyle.LILAC);
            text(g,"Only you and the thief",809,285,11,UiStyle.MUTED);
            text(g,"Other cats see the back",809,302,11,UiStyle.MUTED);
            textCentered(g,(pending.target()==0?"TAKEN FROM YOU: ":"YOU TOOK: ")+revealed.title.toUpperCase(),735,560,14,UiStyle.GOLD);
        }
    }
    private void paintStealTarget(Graphics2D g,int actor,int target,double age) {
        Point from=handDestination(actor),to=center(target);
        double t=reduced?1:Motion.out(age/.5);
        CardMotion.paint(g,PartyCard.STEAL,Motion.mix(from.x,to.x,t),Motion.mix(from.y,to.y,t)-Math.sin(t*Math.PI)*30,.65,(1-t)*-.12,1);
    }
    private void paintPrivateEye(Graphics2D source,int x,int y) {
        var g=(Graphics2D)source.create();
        g.setColor(UiStyle.LILAC);g.setStroke(new BasicStroke(2));
        g.drawOval(x-14,y-8,28,16);g.fillOval(x-3,y-3,6,6);
        g.setColor(UiStyle.PANEL);g.setStroke(new BasicStroke(5));g.drawLine(x-13,y+12,x+13,y-12);
        g.setColor(UiStyle.LILAC);g.setStroke(new BasicStroke(2));g.drawLine(x-13,y+12,x+13,y-12);
        g.dispose();
    }
    private void paintSwap(Graphics2D g,double age) {
        Point a=handDestination(pendingActor),b=handDestination(pending.target());
        var human=new ArrayList<>(beforeAction.hand());if(pendingActor==0)human.remove(PartyCard.SWAP);
        int countA=beforeAction.players().get(pendingActor).cardCount()-1,countB=beforeAction.players().get(pending.target()).cardCount();
        double t=reduced?.5:Motion.smooth((age-.2)/1.2);
        paintHandFan(g,human,countA,(int)Motion.mix(a.x,b.x,t),(int)Motion.mix(a.y,b.y,t)-40,-40*Math.sin(t*Math.PI),pendingActor==0 && t<.5);
        paintHandFan(g,human,countB,(int)Motion.mix(b.x,a.x,t),(int)Motion.mix(b.y,a.y,t)-40,40*Math.sin(t*Math.PI),pending.target()==0 && t<.5);
    }
    private void paintHandFan(Graphics2D g,List<PartyCard> hand,int count,int x,int y,double lift,boolean visible) {
        int step=Math.min(20,430/Math.max(1,count)),start=x-(Math.max(0,count-1)*step+55)/2;
        for(int i=0;i<count;i++) {
            if(visible && i<hand.size())CardView.paint(g,hand.get(i),start+i*step,y+(int)lift,55,79,true);
            else CardView.back(g,start+i*step,y+(int)lift,55,79);
        }
    }
    private static void text(Graphics2D g,String s,int x,int y,int size,Color color) { g.setFont(UiStyle.font(size,true)); g.setColor(color); g.drawString(s,x,y); }
    private static void textCentered(Graphics2D g,String s,int x,int y,int size,Color color) { g.setFont(UiStyle.font(size,true)); g.setColor(color); CardView.centered(g,s,x,y); }
    private static void button(Graphics2D g,Rectangle r,String label,boolean enabled) { PixelArt.box(g,r.x,r.y,r.width,r.height,UiStyle.PANEL,enabled?UiStyle.GOLD:UiStyle.LINE); textCentered(g,label,r.x+r.width/2,r.y+r.height/2+5,14,enabled?UiStyle.GOLD:UiStyle.MUTED); }
}
