package dev.silent.devourer.client;

import dev.silent.devourer.*;
import dev.silent.devourer.entity.DevourerEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

/** Two overlapping streaming voices during a 3.5-second equal-power phase crossfade. */
@EventBusSubscriber(modid=DevourerMod.ID,value=Dist.CLIENT)
public final class BossMusic {
    private static Track current,outgoing;
    private static int retry;
    private static boolean battlePaused;
    public static boolean pausedForBattle(){return battlePaused;}
    public static int activeStage(){return current!=null&&Minecraft.getInstance().getSoundManager().isActive(current)?current.stage:0;}
    @SubscribeEvent public static void pause(ClientPauseChangeEvent.Post e){
        var sm=Minecraft.getInstance().getSoundManager();
        if(e.isPaused()&&(current!=null||outgoing!=null)){sm.pauseAllExcept(SoundSource.UI);battlePaused=true;}
        else if(!e.isPaused()&&battlePaused){sm.resume();battlePaused=false;}
    }
    @SubscribeEvent public static void reload(net.neoforged.neoforge.client.event.sound.SoundEngineLoadEvent e){
        stop(current);stop(outgoing);current=outgoing=null;retry=0;battlePaused=false;
    }
    @SubscribeEvent public static void select(SelectMusicEvent e){if(current!=null||outgoing!=null)e.setMusic(null);}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        var mc=Minecraft.getInstance();if(mc.isPaused())return;
        DevourerEntity boss=null;double nearest=384*384;
        if(mc.level!=null&&mc.player!=null&&mc.player.isAlive()&&!mc.player.isSpectator()&&ClientConfig.MUSIC.get())
            for(var entity:mc.level.entitiesForRendering())if(entity instanceof DevourerEntity b&&b.isAlive()&&b.distanceToSqr(mc.player)<nearest){boss=b;nearest=b.distanceToSqr(mc.player);}
        if(outgoing!=null&&outgoing.isStopped()){stop(outgoing);outgoing=null;}
        if(boss==null){stop(current);stop(outgoing);current=outgoing=null;retry=0;return;}
        int stage=boss.musicStage();
        if(current!=null&&(current.boss!=boss||!mc.getSoundManager().isActive(current))){stop(current);current=null;}
        if(current!=null&&current.stage!=stage){
            stop(outgoing);outgoing=current;outgoing.fadeOut();current=null;retry=0;
        }
        if(current==null&&retry--<=0){current=new Track(boss,stage,outgoing!=null?70:30);mc.getSoundManager().play(current);retry=20;}
    }
    private static void stop(Track t){if(t!=null){Minecraft.getInstance().getSoundManager().stop(t);t.finish();}}
    private static final class Track extends AbstractTickableSoundInstance {
        final DevourerEntity boss;final int stage;
        float gain,from;int age,duration;boolean fadingOut;
        Track(DevourerEntity boss,int stage,int duration){
            super(SoundEvent.createVariableRangeEvent(DevourerMod.id("music.phase_"+stage)),SoundSource.HOSTILE,RandomSource.create());
            this.boss=boss;this.stage=stage;this.duration=duration;
            looping=true;relative=true;attenuation=SoundInstance.Attenuation.NONE;volume=0;
        }
        void fadeOut(){fadingOut=true;from=gain;age=0;duration=70;}
        void finish(){stop();}
        @Override public boolean canStartSilent(){return true;}
        @Override public void tick(){
            var mc=Minecraft.getInstance();if(mc.isPaused())return;
            if(mc.level!=boss.level()||boss.isRemoved()||!boss.isAlive()||mc.player==null||!mc.player.isAlive()){stop();return;}
            float t=Math.min(1,++age/(float)duration);
            gain=fadingOut?from*(float)Math.cos(t*Math.PI/2):(float)Math.sin(t*Math.PI/2);
            volume=Math.max(0,gain)*ClientConfig.MUSIC_VOLUME.get().floatValue();
            if(fadingOut&&age>=duration)stop();
        }
    }
}
