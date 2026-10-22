package dev.silent.devourer.test;

import dev.silent.devourer.*;
import dev.silent.devourer.client.BossMusic;
import dev.silent.devourer.combat.*;
import dev.silent.devourer.entity.*;
import net.minecraft.client.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import java.util.*;

/** Silent, isolated integration test for summon/transition/quotes and actual OpenAL pause. */
@EventBusSubscriber(modid="devourer_tests",value=Dist.CLIENT)
public final class CinematicSmokeTest {
    private static int scene,phaseTwoAt;
    private static DevourerEntity boss;
    private static final Set<Integer> steps=new HashSet<>();
    private static long pauseAt;
    private static boolean pauseMeasured;
    static void tick(Minecraft mc){
        if(mc.player==null||mc.getSingleplayerServer()==null||mc.isPaused())return;
        scene++;var server=mc.getSingleplayerServer();var id=mc.player.getUUID();
        if(scene==1){
            mc.options.guiScale().set(2);mc.resizeGui();mc.options.improvedTransparency().set(false);
            mc.options.particles().set(net.minecraft.server.level.ParticleStatus.ALL);
            ClientConfig.MUSIC.set(true);ClientConfig.MUSIC_VOLUME.set(.8);ClientConfig.ATMOSPHERE.set(1D);ClientConfig.LOW_FLASH.set(false);
            server.execute(()->{
                server.setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);
                var stale=new ArrayList<net.minecraft.world.entity.Entity>();for(var e:server.getLevel(net.minecraft.world.level.Level.END).getAllEntities())if(e instanceof DevourerEntity||e instanceof SummoningRitual||e instanceof CosmicHazard||e instanceof DevourerSegment||e instanceof LaserVolleyEntity)stale.add(e);stale.forEach(net.minecraft.world.entity.Entity::discard);
                var p=server.getPlayerList().getPlayer(id);p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();
                p.teleportTo(server.getLevel(net.minecraft.world.level.Level.END),0,81,0,java.util.Set.of(),0,0,true);
                camera(p,new Vec3(0,81,0),new Vec3(0,87,20));p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,DevourerMod.COSMIC_WORM.toStack());
            });
        }
        if(scene==30)server.execute(()->DevourerEntity.trySummon(server.getLevel(net.minecraft.world.level.Level.END),server.getPlayerList().getPlayer(id)));
        if(scene==40)server.execute(()->camera(server.getPlayerList().getPlayer(id),new Vec3(12,86,16),new Vec3(0,84,0)));
        if(scene==90)capture(mc,"01-floating-worm");
        if(scene==145)server.execute(()->camera(server.getPlayerList().getPlayer(id),new Vec3(12,83,0),new Vec3(0,81,0).add(SummoningRitual.SKY_DIRECTION.scale(120))));
        if(scene==220)capture(mc,"02-fracture");
        if(scene==350)capture(mc,"03-cosmos");
        if(scene==425)capture(mc,"04-open-sky");
        if(scene==455)server.execute(()->{for(var e:server.getLevel(net.minecraft.world.level.Level.END).getAllEntities())if(e instanceof DevourerEntity head)boss=head;});
        if(scene==490)capture(mc,"05-arrival-title");
        if(scene==530)audioState(mc,"before-pause");
        if(scene==550){pauseAt=System.nanoTime();mc.pauseGame(false);}
        if(scene==580)audioState(mc,"after-resume");
        if(scene==620)server.execute(()->boss.announce(2));
        if(scene==665)capture(mc,"06-gradient-quote");
        if(scene==710)server.execute(()->{boss.setHealth(boss.getMaxHealth()*.6F);camera(server.getPlayerList().getPlayer(id),new Vec3(45,99,35),new Vec3(12,128,0));});
        if(scene>710&&phaseTwoAt==0){
            for(var e:mc.level.entitiesForRendering())if(e instanceof DevourerEntity head){
                if(head.phase()==DevourerEntity.Phase.TRANSITION&&steps.add(head.transitionStep()))capture(mc,"transition-"+head.transitionStep());
                if(head.phaseTwo()){phaseTwoAt=scene;System.out.println("DEVOURER_CINEMATIC transition=completed scene="+scene);}
            }
        }
        if(phaseTwoAt>0){
            int dt=scene-phaseTwoAt;
            if(dt==40){capture(mc,"07-phase-two-quote");audioState(mc,"phase-two");}
            if(dt==180)server.execute(()->{
                boss.setNoAi(true);boss.announce(4);var p=server.getPlayerList().getPlayer(id);camera(p,new Vec3(55,110,85),new Vec3(0,82,0));
                var beams=LaserPatterns.combat(LaserPatterns.Pattern.GRID,net.minecraft.util.RandomSource.create(9),new Vec3(0,1.62,0));
                var volley=LaserVolleyEntity.spawn(boss,new Vec3(0,82,0),List.of(beams),60,0,-1,0,Vec3.ZERO,new Vec3(0,0,1));boss.trackVolley(volley);
                System.out.println("DEVOURER_CINEMATIC grid_beams="+beams.size());
            });
            if(dt==220)capture(mc,"08-readable-warning");
            if(dt==246)capture(mc,"09-readable-beams");
            if(dt==270)mc.reloadResourcePacks().thenRun(()->System.out.println("DEVOURER_CINEMATIC reload=complete"));
            if(dt==330){audioState(mc,"after-reload");server.execute(()->boss.discard());}
            if(dt==380){capture(mc,"10-cleanup");System.out.println("DEVOURER_CINEMATIC completed=true music="+BossMusic.activeStage()+" muted="+mc.options.getFinalSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER));mc.stop();}
        }
        if(scene>2200)throw new IllegalStateException("Cinematic transition never completed");
    }
    @SubscribeEvent public static void pausedFrame(RenderFrameEvent.Pre event){
        if(!Boolean.getBoolean("devourer.qaCinematic")||pauseAt==0)return;
        var mc=Minecraft.getInstance();double elapsed=(System.nanoTime()-pauseAt)/1e9;
        if(elapsed>1&&!pauseMeasured&&mc.isPaused()){pauseMeasured=true;audioState(mc,"paused");System.out.println("DEVOURER_CINEMATIC gamePaused="+mc.isPaused()+" battlePaused="+BossMusic.pausedForBattle());}
        if(elapsed>2.5){mc.gui.setScreen(null);pauseAt=0;}
    }
    private static void audioState(Minecraft mc,String tag){
        try{
            var f=net.minecraft.client.sounds.SoundManager.class.getDeclaredField("soundEngine");f.setAccessible(true);Object engine=f.get(mc.getSoundManager());
            var mapField=net.minecraft.client.sounds.SoundEngine.class.getDeclaredField("instanceToChannel");mapField.setAccessible(true);
            var map=(Map<?,?>)mapField.get(engine);
            for(var entry:map.entrySet())if(entry.getKey().getClass().getName().endsWith("BossMusic$Track")){
                int identity=System.identityHashCode(entry.getKey());var sound=(net.minecraft.client.resources.sounds.SoundInstance)entry.getKey();
                if(sound.getSource()!=net.minecraft.sounds.SoundSource.HOSTILE)throw new IllegalStateException("Boss music must use Hostile Creatures volume");
                ((net.minecraft.client.sounds.ChannelAccess.ChannelHandle)entry.getValue()).execute(channel->{
                    try{var field=com.mojang.blaze3d.audio.Channel.class.getDeclaredField("source");field.setAccessible(true);int source=field.getInt(channel);
                        int state=org.lwjgl.openal.AL10.alGetSourcei(source,org.lwjgl.openal.AL10.AL_SOURCE_STATE);float gain=org.lwjgl.openal.AL10.alGetSourcef(source,org.lwjgl.openal.AL10.AL_GAIN);
                        System.out.println("DEVOURER_CINEMATIC_AUDIO tag="+tag+" identity="+identity+" category="+sound.getSource()+" state="+state+" gain="+gain);
                        if(gain!=0)throw new IllegalStateException("QA must remain silent");
                    }catch(ReflectiveOperationException ex){throw new IllegalStateException(ex);}
                });return;
            }
            throw new IllegalStateException("Missing soundtrack at "+tag);
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    private static void camera(ServerPlayer p,Vec3 position,Vec3 target){Vec3 d=target.subtract(position.add(0,p.getEyeHeight(),0));p.teleportTo(p.level(),position.x,position.y,position.z,Set.of(),(float)Math.toDegrees(Math.atan2(-d.x,d.z)),(float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance())),true);}
    private static void capture(Minecraft mc,String name){Screenshot.grab(mc.gameDirectory,"fix-"+name+".png",mc.gameRenderer.mainRenderTarget(),1,message->System.out.println("DEVOURER_CINEMATIC_SCREENSHOT "+name));}
}
