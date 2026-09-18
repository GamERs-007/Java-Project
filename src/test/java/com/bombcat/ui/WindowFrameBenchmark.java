package com.bombcat.ui;

import com.bombcat.engine.*;
import javax.swing.*;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import static com.bombcat.engine.PartyCard.*;

/** Actual Swing window paint intervals, including EDT scheduling and display blits. */
public final class WindowFrameBenchmark {
    public static void main(String[] args)throws Exception {
        for(String scene:List.of("idle","explosion","steal")) {
            var done=new CountDownLatch(1);
            SwingUtilities.invokeAndWait(()->{
                try {
                    var table=new PartyTable(()->{});table.start(5,42,false);
                    var ctor=PartyGame.class.getDeclaredConstructor(List.class,List.class);ctor.setAccessible(true);
                    var game=ctor.newInstance(List.of(List.of(PartyCard.values()),Collections.nCopies(40,KIT),List.of(KIT),List.of(KIT),List.of(KIT)),List.of(BOMBCAT,PREDICT,BOMBCAT));
                    if(scene.equals("explosion"))game.apply(0,PartyGame.Move.draw());
                    set(table,"game",game);set(table,"view",game.view(0));set(table,"event",game.event());
                    if(scene.equals("explosion")) {
                        set(table,"beforeAction",game.view(0));set(table,"afterAction",game.view(0));
                        set(table,"event",new PartyGame.Event("EXPLODE",0,0,BOMBCAT,"",List.of(),0));
                        set(table,"phase",PartyTable.Phase.EFFECT);set(table,"phaseAt",System.nanoTime());
                    }else if(scene.equals("steal")) {
                        set(table,"stealTarget",1);var layout=PartyTable.class.getDeclaredMethod("layoutHiddenCards");layout.setAccessible(true);layout.invoke(table);
                    }
                    var frame=new JFrame("BombCat animation performance check");frame.setContentPane(table);frame.setSize(1280,900);frame.setLocationRelativeTo(null);
                    var old=RepaintManager.currentManager(table);long begin=System.nanoTime();var intervals=new ArrayList<Long>();var paints=new ArrayList<Long>();
                    RepaintManager.setCurrentManager(new RepaintManager(){long previous;
                        @Override public void paintDirtyRegions(){long start=System.nanoTime();super.paintDirtyRegions();long end=System.nanoTime();
                            if(start-begin>1_000_000_000L){if(previous!=0)intervals.add(end-previous);paints.add(end-start);previous=end;}
                        }
                    });
                    var control=new javax.swing.Timer(16,e->{try {
                        long now=System.nanoTime();long age=(now-begin)%1_100_000_000L;
                        if(scene.equals("explosion"))set(table,"phaseAt",now-age);
                        if(scene.equals("steal"))set(table,"shuffleAt",now-age);
                        if(now-begin>5_000_000_000L) {
                            ((javax.swing.Timer)e.getSource()).stop();table.stop();frame.dispose();RepaintManager.setCurrentManager(old);
                            intervals.sort(Long::compare);paints.sort(Long::compare);
                            double avg=intervals.stream().mapToLong(Long::longValue).average().orElseThrow()/1e6;
                            System.out.printf(Locale.ROOT,"window %s: %.1f fps, interval p95 %.2f ms, paint p95 %.2f ms, frames %d%n",scene,1000/avg,intervals.get((int)(intervals.size()*.95))/1e6,paints.get((int)(paints.size()*.95))/1e6,intervals.size());
                            done.countDown();
                        }
                    }catch(Exception ex){throw new RuntimeException(ex);}});
                    frame.setVisible(true);control.start();
                }catch(Exception ex){throw new RuntimeException(ex);}
            });
            if(!done.await(15,java.util.concurrent.TimeUnit.SECONDS))throw new IllegalStateException("Window benchmark timed out");
        }
    }
    private static void set(Object target,String name,Object value)throws Exception {var f=target.getClass().getDeclaredField(name);f.setAccessible(true);f.set(target,value);}
}
