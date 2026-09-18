package com.bombcat.ui;

import com.bombcat.engine.*;
import javax.swing.*;
import java.awt.image.BufferedImage;
import java.util.*;
import static com.bombcat.engine.PartyCard.*;

/** Manual render benchmark: run after test-compile; excludes PNG encoding and setup. */
public final class AnimationBenchmark {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            try {
                for(int width:new int[]{1180,1920,2560})for(String scene:List.of("idle","explosion","steal","return")) {
                    var table=new PartyTable(()->{});table.setSize(width,width*760/1180);table.start(5,42,false);table.stop();
                    var ctor=PartyGame.class.getDeclaredConstructor(List.class,List.class);ctor.setAccessible(true);
                    var game=ctor.newInstance(List.of(List.of(PartyCard.values()),Collections.nCopies(40,KIT),List.of(KIT),List.of(KIT),List.of(KIT)),List.of(BOMBCAT,PREDICT,BOMBCAT));
                    if(scene.equals("explosion")||scene.equals("return"))game.apply(0,PartyGame.Move.draw());
                    set(table,"game",game);set(table,"view",game.view(0));set(table,"event",game.event());
                    if(scene.equals("explosion")) {
                        set(table,"beforeAction",game.view(0));game.advanceTime(15000);
                        // Nine Lives saves this fixture; only the presentation needs an explosion event.
                        set(table,"event",new PartyGame.Event("EXPLODE",0,0,BOMBCAT,"",List.of(),0));
                        set(table,"afterAction",game.view(0));set(table,"phase",PartyTable.Phase.EFFECT);
                    } else if(scene.equals("return")) {
                        table.beginAction(0,PartyGame.Move.play(KIT),-1);table.advancePresentation(System.nanoTime()+1_000_000_000L);
                    } else if(scene.equals("steal")) {
                        set(table,"stealTarget",1);var layout=PartyTable.class.getDeclaredMethod("layoutHiddenCards");layout.setAccessible(true);layout.invoke(table);
                    }
                    var image=new BufferedImage(table.getWidth(),table.getHeight(),BufferedImage.TYPE_INT_RGB);
                    var graphics=image.createGraphics();long[] samples=new long[180];
                    for(int i=-60;i<samples.length;i++) {
                        long age=(long)(((scene.equals("return")?.55:0)+(i+60)%36/30.0)*1e9);
                        set(table,"phaseAt",System.nanoTime()-age);set(table,"shuffleAt",System.nanoTime()-age);
                        long start=System.nanoTime();table.paint(graphics);if(i>=0)samples[i]=System.nanoTime()-start;
                    }
                    graphics.dispose();Arrays.sort(samples);
                    double mean=Arrays.stream(samples).average().orElseThrow()/1e6;
                    System.out.printf(Locale.ROOT,"%dx%d %-9s mean %.2f ms p95 %.2f ms p99 %.2f ms render-capacity %.1f fps%n",width,table.getHeight(),scene,mean,samples[171]/1e6,samples[178]/1e6,1000/mean);
                }
            } catch(Exception e){throw new RuntimeException(e);}
        });
    }
    private static void set(Object target,String name,Object value)throws Exception {var f=target.getClass().getDeclaredField(name);f.setAccessible(true);f.set(target,value);}
}
