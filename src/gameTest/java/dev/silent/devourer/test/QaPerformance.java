package dev.silent.devourer.test;
import java.util.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
@EventBusSubscriber(modid="devourer_tests",value=Dist.CLIENT)
public final class QaPerformance {
    private static long previous;
    private static final ArrayList<Double> frames=new ArrayList<>();
    @SubscribeEvent public static void frame(RenderFrameEvent.Pre e){
        if(System.getProperty("devourer.qaProfile","").isEmpty()&&!Boolean.getBoolean("devourer.qaRemote"))return;
        long now=System.nanoTime();if(previous!=0&&frames.size()<100000)frames.add((now-previous)/1e6);previous=now;
    }
    static void report(String tag){
        if(frames.isEmpty())return;Collections.sort(frames);
        System.out.printf(java.util.Locale.ROOT,"DEVOURER_PERF scene=%s n=%d p50_ms=%.3f p95_ms=%.3f p99_ms=%.3f max_ms=%.3f%n",tag,frames.size(),q(.5),q(.95),q(.99),q(1));frames.clear();
    }
    private static double q(double f){return frames.get(Math.min(frames.size()-1,(int)(frames.size()*f)));}
}
