package dev.silent.devourer.test;
import dev.silent.devourer.*;
import dev.silent.devourer.entity.*;
import dev.silent.devourer.client.*;
import net.minecraft.client.*;
import java.util.*;

final class RemoteSmokeTest {
    private static int ticks,joined;
    private static boolean overlap,localFlash;
    private static final Set<String> scenes=new HashSet<>();
    static void tick(Minecraft mc){
        ticks++;if(mc.player==null){if(ticks>1600)throw new IllegalStateException("Dedicated connection timed out");return;}
        joined++;mc.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
        if(joined==1){mc.options.guiScale().set(2);mc.resizeGui();mc.options.framerateLimit().set(260);mc.options.enableVsync().set(false);ClientConfig.LOW_FLASH.set(false);ClientConfig.ATMOSPHERE.set(1D);ClientConfig.CUSTOM_BAR.set(true);}
        if(joined==50)capture(mc,"trophy-placed");
        if(joined==65)mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        if(joined==78)capture(mc,"trophy-worn");
        if(joined==85)mc.options.setCameraType(CameraType.FIRST_PERSON);
        if(joined==300)capture(mc,"ritual-sky");
        if(joined==575)capture(mc,"large-boss-hud");
        for(var e:mc.level.entitiesForRendering())if(e instanceof LaserVolleyEntity volley){
            if(volley.age()>volley.warning()/2&&volley.age()<volley.warning()&&scenes.add("laser-warning"))capture(mc,"laser-warning");
            if(volley.age()>=volley.warning()+4&&volley.age()<volley.warning()+10&&scenes.add("laser-active"))capture(mc,"laser-active");
        }
        if(joined==1450)capture(mc,"phase-two-moving");
        if(joined==2050){require(overlap,"No overlapping phase music observed");require(localFlash,"Local segment flash never synchronized");require(scenes.contains("phase-two"),"Phase two never synchronized");require(scenes.contains("laser-warning")&&scenes.contains("laser-active"),"Laser stages never synchronized");System.out.println("WSDOG_REMOTE completed=true music_crossfade=true local_flash=true master="+mc.options.getFinalSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER));mc.stop();}
        int flashing=0;for(var e:mc.level.entitiesForRendering())if(e instanceof DevourerSegment s&&s.hitFlash())flashing++;
        if(flashing>0){require(flashing==1,"More than the struck segment flashed");localFlash=true;}
        for(var e:mc.level.entitiesForRendering())if(e instanceof DevourerEntity b){
            String s=b.phase()==DevourerEntity.Phase.TRANSITION?"transition-"+b.transitionStep():b.phaseTwo()?"phase-two":"";
            if(!s.isEmpty()&&scenes.add(s))capture(mc,s);
        }
        try{
            var cf=BossMusic.class.getDeclaredField("current");cf.setAccessible(true);var of=BossMusic.class.getDeclaredField("outgoing");of.setAccessible(true);
            var current=cf.get(null);var outgoing=of.get(null);
            if(current!=null&&outgoing!=null){var gain=current.getClass().getDeclaredField("gain");gain.setAccessible(true);float a=gain.getFloat(current),b=gain.getFloat(outgoing);if(a>.1F&&b>.1F){if(!overlap)System.out.println("WSDOG_REMOTE crossfade gains="+a+","+b);overlap=true;}}
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    private static void capture(Minecraft mc,String tag){
        if(net.neoforged.fml.ModList.get().isLoaded("iris")) System.out.println("WSDOG_REMOTE shader="+activeShaderPack());
        QaPerformance.report(tag);Screenshot.grab(mc.gameDirectory,"remote-"+tag+".png",mc.gameRenderer.mainRenderTarget(),1,m->{});System.out.println("WSDOG_REMOTE scene="+tag+" fps="+mc.getFps()+" music="+BossMusic.activeStage()+" server="+mc.getCurrentServer().ip);
    }
    static String activeShaderPack(){
        try {
            var iris=Class.forName("net.irisshaders.iris.Iris");var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            require((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris silently disabled shaders");
            require(((Optional<?>)iris.getMethod("getStoredError").invoke(null)).isEmpty(),"Iris stored a shader compilation error");
            return String.valueOf(iris.getMethod("getCurrentPackName").invoke(null));
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    private static void require(boolean b,String text){if(!b)throw new IllegalStateException(text);}
}
