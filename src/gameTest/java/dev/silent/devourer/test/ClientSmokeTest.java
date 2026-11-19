package dev.silent.devourer.test;

import dev.silent.devourer.*;
import dev.silent.devourer.client.BossMusic;
import dev.silent.devourer.combat.LaserPatterns;
import dev.silent.devourer.entity.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.*;

/** Development-only integration scene. Never packaged in the release JAR. */
@EventBusSubscriber(modid="devourer_tests",value=Dist.CLIENT)
public final class ClientSmokeTest {
    private static int ticks,scene;
    private static boolean prepared;
    private static DevourerEntity boss;
    private static final Set<String> captured=new HashSet<>();
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if(!Boolean.getBoolean("devourer.qa"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;ticks++;
        if(!System.getProperty("devourer.qaProfile","").isEmpty()){mc.options.framerateLimit().set(260);mc.options.enableVsync().set(false);}
        // QA is always silent; this instance has its own options.txt.
        mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0D);
        mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MUSIC).set(0D);
        if (Boolean.getBoolean("devourer.qaAudio")) {
            if (!prepared && mc.isGameLoadFinished()) {
                prepared = true;
                checkBundledAudio(mc);
                mc.stop();
            }
            return;
        }
        if(Boolean.getBoolean("devourer.qaDifficulty")){DifficultySmokeTest.tick(mc);return;}
        if(Boolean.getBoolean("devourer.qaSurvival")){SurvivalCombatTest.tick(mc);return;}
        if(Boolean.getBoolean("devourer.qaRemote")){RemoteSmokeTest.tick(mc);return;}
        if(Boolean.getBoolean("devourer.qaArrows")){ArrowHitboxSmokeTest.tick(mc);return;}
        if(Boolean.getBoolean("devourer.qaDash")){DashTrackSmokeTest.tick(mc);return;}
        if(Boolean.getBoolean("devourer.qaHud")){HudSmokeTest.tick(mc);return;}
        if(Boolean.getBoolean("devourer.qaCinematic")){CinematicSmokeTest.tick(mc);return;}
        mc.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
        if(mc.player==null||mc.getSingleplayerServer()==null){if(ticks>1000)mc.stop();return;}
        var server=mc.getSingleplayerServer();var id=mc.player.getUUID();
        if(!prepared) {
            prepared=true;mc.options.improvedTransparency().set(false);mc.options.guiScale().set(2);mc.resizeGui();mc.options.particles().set(ParticleStatus.ALL);
            ClientConfig.LOW_FLASH.set(false);ClientConfig.MUSIC.set(true);ClientConfig.ATMOSPHERE.set(1.0);
            server.execute(()->{
                server.setDifficulty(Difficulty.NORMAL,true);var p=server.getPlayerList().getPlayer(id);
                p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();
                camera(p,new Vec3(65,92,-35),new Vec3(0,80,-35));
                var stale=new ArrayList<net.minecraft.world.entity.Entity>();
                for(var e:server.overworld().getAllEntities())if(e instanceof DevourerEntity||e instanceof CosmicHazard||e instanceof LaserVolleyEntity||e instanceof DevourerSegment)stale.add(e);
                stale.forEach(net.minecraft.world.entity.Entity::discard);
            });
        }
        scene++;
        if(scene==80)capture(mc,"01-empty");
        if(scene==90)checkAudio(mc);
        if(scene==100)server.execute(()->{
            boss=new DevourerEntity(DevourerMod.BOSS.get(),server.overworld());boss.setPos(0,78,15);boss.setNoAi(true);server.overworld().addFreshEntity(boss);
            server.getPlayerList().getPlayer(id).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,DevourerMod.COSMIC_WORM.toStack());
        });
        if(scene==200)capture(mc,"02-overview");
        if(scene==220)server.execute(()->camera(server.getPlayerList().getPlayer(id),new Vec3(19,83,31),new Vec3(0,81,15)));
        if(scene==270)capture(mc,"03-head-hud");
        for(int i=0;i<4;i++) {
            final int index=i;int start=300+i*120;
            if(scene==start)server.execute(()->{fixture(LaserPatterns.Pattern.values()[index],0,60,false);camera(server.getPlayerList().getPlayer(id),new Vec3(65,129,95),new Vec3(0,82,0));});
            if(scene==start+35)capture(mc,"04-"+LaserPatterns.Pattern.values()[i].name().toLowerCase()+"-warning");
            if(scene==start+68)capture(mc,"05-"+LaserPatterns.Pattern.values()[i].name().toLowerCase()+"-active");
        }
        if(scene==800)server.execute(()->{boss.collapseMusic();boss.effect(CosmicHazard.VORTEX,new Vec3(0,96,0),new Vec3(0,1,0),220);camera(server.getPlayerList().getPlayer(id),new Vec3(32,119,55),new Vec3(0,96,0));});
        if(scene==860)capture(mc,"06-vortex");
        if(scene==890)server.execute(()->boss.effect(CosmicHazard.CRACK,new Vec3(0,96,0),new Vec3(3,0,0),50));
        if(scene==905)capture(mc,"07-fracture");
        if(scene==925)capture(mc,"07b-fracture-inner-faded");
        if(scene==938)capture(mc,"07c-fracture-edge-faded");
        if(scene==1020)server.execute(()->{boss.enterPhaseTwo();boss.setHealth(boss.getMaxHealth()*.2F);boss.effect(CosmicHazard.UNLEASH,new Vec3(0,96,0),Vec3.ZERO,50);for(int i=-1;i<=1;i++)boss.effect(CosmicHazard.FIREBALL,new Vec3(i*8,99,15),new Vec3(0,0,.04),140);});
        if(scene==1032)capture(mc,"08-unleash");
        if(scene==1080)capture(mc,"09-cosmic-fireballs");
        if(scene==1160)server.execute(()->{fixture(LaserPatterns.Pattern.GRID,1,70,true);camera(server.getPlayerList().getPlayer(id),new Vec3(50,115,80),new Vec3(0,82,0));});
        if(scene==1180)capture(mc,"10-deceptive-first-warning");
        if(scene==1215)capture(mc,"11-deceptive-second-warning");
        if(scene==1238)capture(mc,"12-deceptive-first-fire");
        if(scene==1255)capture(mc,"13-deathray");
        if(scene==1290){mc.options.improvedTransparency().set(true);ClientConfig.LOW_FLASH.set(true);mc.options.particles().set(ParticleStatus.MINIMAL);mc.options.guiScale().set(3);mc.resizeGui();}
        if(scene==1300)server.execute(()->fixture(LaserPatterns.Pattern.CAGE,2,70,true));
        if(scene==1340)capture(mc,"14-triple-minimal-warning");
        if(scene==1378)capture(mc,"15-triple-minimal-fire");
        if(scene==1420)mc.reloadResourcePacks().thenRun(()->{checkAudio(mc);System.out.println("DEVOURER_QA_RESOURCE_RELOAD_OK");});
        if(scene==1490){capture(mc,"16-gui-scale-3-reloaded");System.out.println("DEVOURER_QA_RELOAD_STATE paused="+mc.isPaused()+" enabled="+ClientConfig.MUSIC.get());}
        if(scene==1510)server.execute(()->{var p=server.getPlayerList().getPlayer(id);camera(p,new Vec3(65,92,-35),new Vec3(0,80,-35));boss.damageCooldownTime=0;boss.hurtServer(server.overworld(),server.overworld().damageSources().playerAttack(p),100000);});
        if(scene==1620)capture(mc,"17-death-cascade");
        if(scene==1740){capture(mc,"18-cleanup");server.execute(()->System.out.println("DEVOURER_QA_CLEANUP removed="+boss.isRemoved()+" tickets="+boss.heldChunkCount()));}
        if(scene==1760&&Boolean.getBoolean("devourer.qaShort")){mc.options.improvedTransparency().set(false);mc.stop();return;}
        if(scene==1780) {
            ClientConfig.LOW_FLASH.set(false);mc.options.particles().set(ParticleStatus.ALL);mc.options.guiScale().set(2);mc.resizeGui();
            server.execute(()->{var p=server.getPlayerList().getPlayer(id);p.teleportTo(server.getLevel(net.minecraft.world.level.Level.END),0,81,0,java.util.Set.of(),0,0,true);camera(p,new Vec3(0,81,0),new Vec3(0,81,32));DevourerEntity.trySummonImmediately(p.level(),p);for(var e:p.level().getAllEntities())if(e instanceof DevourerEntity head&&head.isAlive())boss=head;});
        }
        if(scene==2190)server.execute(()->boss.setHealth(boss.getMaxHealth()*.74F));
        if(scene==2380)server.execute(()->boss.setHealth(boss.getMaxHealth()*.6F));
        if(scene==3020)server.execute(()->boss.setHealth(boss.getMaxHealth()*.2F));
        if(scene>1780&&scene<4650) {
            if(scene%10==0)server.execute(()->{var p=server.getPlayerList().getPlayer(id);camera(p,p.position(),boss.position().add(0,2,0));});
            for(var e:mc.level.entitiesForRendering())if(e instanceof DevourerEntity head) {
                String tag=head.phase()==DevourerEntity.Phase.TRANSITION?"transition-"+head.transitionStep():head.chargeTell()==2?"surge-"+head.stage():head.phase().name().toLowerCase()+"-"+head.stage();
                if(captured.add(tag))capture(mc,"live-"+tag);
            }
        }
        if(scene==4650)server.execute(()->boss.discard());
        if(scene==4690){System.out.println("DEVOURER_QA_LIVE_PHASES="+captured);mc.stop();}
    }
    private static void fixture(LaserPatterns.Pattern pattern,int mode,int warning,boolean big) {
        var groups=new ArrayList<List<LaserPatterns.Beam>>();Vec3 origin=new Vec3(0,82,0);
        for(int i=0;i<(mode==2?3:mode==1?2:1);i++)groups.add(new ArrayList<>(LaserPatterns.combat(LaserPatterns.Pattern.values()[(pattern.ordinal()+i)%4],net.minecraft.util.RandomSource.create(5678+i),new Vec3(0,1.62,0))));
        Vec3 muzzle=new Vec3(-15,9,-35),direction=muzzle.scale(-1).normalize();
        if(big)groups.getLast().add(new LaserPatterns.Beam(muzzle,direction,140,4));
        var v=LaserVolleyEntity.spawn(boss,origin,groups,warning,mode,-1,0,muzzle,direction);boss.trackVolley(v);
    }
    private static void checkAudio(Minecraft mc) {
        for(String name:new String[]{"spawn","charge","rift_build","rift_open","fireball","laser_warn","laser_fire","laser_big","rift_crack","rift_break","death","death_impact","segment_break","armor_hit","music.phase_1","music.phase_2"}) {
            var event=mc.getSoundManager().getSoundEvent(DevourerMod.id(name));int expected=name.equals("laser_big")?2:name.equals("segment_break")?4:1;
            if(event==null||event.getWeight()!=expected)throw new IllegalStateException("Wrong sound pack mapping/order for "+name);
            var sound=event.getSound(net.minecraft.util.RandomSource.create(1));
            if(!sound.getLocation().toString().startsWith("wsdog:calamity/"))throw new IllegalStateException("Original audio was not selected: "+name);
            if (sound.shouldStream() != name.startsWith("music.")) throw new IllegalStateException("Wrong streaming mode for " + name);
            System.out.println("DEVOURER_QA_ORIGINAL_AUDIO "+name+"="+sound.getLocation());
        }
    }
    private static void checkBundledAudio(Minecraft mc) {
        var jar = ModList.get().getModFileById(DevourerMod.ID).getFile().getFilePath();
        var packs = mc.getResourcePackRepository().getSelectedIds();
        if (!Files.isRegularFile(jar) || packs.stream().anyMatch(id -> id.startsWith("file/"))) {
            throw new IllegalStateException("Expected the release JAR and no external resource packs: " + jar + ", " + packs);
        }
        checkAudio(mc);
        var recordings = mc.getResourceManager().listResources("sounds/calamity", id ->
                id.getNamespace().equals(DevourerMod.ID) && id.getPath().endsWith(".ogg"));
        if (recordings.size() != 18) throw new IllegalStateException("Expected 18 recordings, got " + recordings.size());
        recordings.forEach((id, resource) -> {
            try (var input = resource.open(); var decoder = new JOrbisAudioStream(input)) {
                float[] peak = {0F};
                while (decoder.readChunk(sample -> peak[0] = Math.max(peak[0], Math.abs(sample)))) {
                    // Read through the final Ogg page, including the streamed phase tracks.
                }
                if (!(peak[0] > 0 && Float.isFinite(peak[0]))) throw new IllegalStateException("Invalid PCM for " + id);
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot decode " + id, e);
            }
        });
        System.out.println("WSDOG_BUNDLED_AUDIO decoded=" + recordings.size() + " jar=" + jar.getFileName()
                + " packs=" + packs + " master=" + mc.options.getFinalSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER));
    }
    private static void camera(ServerPlayer p,Vec3 position,Vec3 target) {
        Vec3 d=target.subtract(position.add(0,p.getEyeHeight(),0));float yaw=(float)Math.toDegrees(Math.atan2(-d.x,d.z)),pitch=(float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance()));
        p.teleportTo(p.level(),position.x,position.y,position.z,Set.of(),yaw,pitch,true);
    }
    private static void capture(Minecraft mc,String name) {
        QaPerformance.report(name);
        Screenshot.grab(mc.gameDirectory,"devourer-"+name+".png",mc.gameRenderer.mainRenderTarget(),1,message->System.out.println("DEVOURER_QA_SCREENSHOT "+name+" "+message.getString()));
        System.out.println("DEVOURER_QA_METRIC scene="+name+" fps="+mc.getFps()+" music="+BossMusic.activeStage());
        if(mc.getSingleplayerServer()!=null)mc.getSingleplayerServer().execute(()->System.out.println("DEVOURER_QA_SERVER scene="+name+" mspt="+mc.getSingleplayerServer().getAverageTickTimeNanos()/1_000_000.0+" tickets="+(boss==null?0:boss.heldChunkCount())));
    }
}
