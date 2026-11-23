package dev.silent.devourer.test;

import dev.silent.devourer.*;
import dev.silent.devourer.client.BossMusic;
import dev.silent.devourer.combat.*;
import dev.silent.devourer.entity.*;
import net.minecraft.client.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.*;

/** Silent, isolated integration test for summon/transition/quotes and actual OpenAL pause. */
@EventBusSubscriber(modid="devourer_tests",value=Dist.CLIENT)
public final class CinematicSmokeTest {
    private static int scene,phaseTwoAt;
    private static DevourerEntity boss;
    private static final Set<Integer> steps=new HashSet<>();
    private static final Set<Integer> crackBeats=new HashSet<>();
    private static long pauseAt;
    private static boolean pauseMeasured;
    private static final Vec3 ANCHOR = new Vec3(72,110,-48);
    private static boolean hidHud, sawMouth, sawHiddenTail, sawClosing, sawBurst, intakeView, checkView, sawPhaseCharge;
    private static int waitingTicks, firstTransition, combatExitAt, fovSamples, angleSamples;
    private static net.minecraft.world.entity.Mob impactTarget;
    private static boolean sawLaserGuide, sawLaserFire, sawFireImpact;
    private static int ordinaryLaunch = -1, ordinaryBite = -1;
    private static boolean ordinaryClosed, riftBite;
    private static float originalFov, originalYaw, originalPitch, originalRoll, maxFovOffset, maxAngleOffset;
    private static final float[] beatFov=new float[4];
    private static int currentBeat, recoverySamples, controlProbe, controlSamples;
    private static float dashFov, dashTilt, recoveredFov, recoveredTilt, maxYawOffset, controlFov, controlTilt;
    private static double savedFovScale, savedTiltScale;
    private static float playerYaw, playerPitch, aimChange, ordinaryShake;
    private static final Reversals breakShake=new Reversals(), passingShake=new Reversals();
    private static boolean measureOrdinary;

    private static final class Reversals {
        int sign, count;
        void sample(float angle) {
            if(Math.abs(angle)<.04F)return;
            int next=angle>0 ? 1 : -1;
            if(sign!=0 && sign!=next)count++;
            sign=next;
        }
    }
    private static String frameFolder;
    private static final boolean QUIET = Boolean.getBoolean("devourer.qaLowFlash");
    static void tick(Minecraft mc){
        if(mc.player==null||mc.getSingleplayerServer()==null){
            if(mc.isGameLoadFinished()&&++waitingTicks>1400)throw new IllegalStateException("Cinematic QA world did not open");
            return;
        }
        if(mc.isPaused())return;
        scene++;currentBeat=0;var server=mc.getSingleplayerServer();var id=mc.player.getUUID();
        if(scene==1){
            try {
                var screenshots=Files.createDirectories(mc.gameDirectory.toPath().resolve("screenshots"));
                frameFolder=Files.createTempDirectory(screenshots,"cinema-").getFileName().toString();
                System.out.println("DEVOURER_CINEMATIC frames="+frameFolder);
            } catch(IOException error){throw new UncheckedIOException(error);}
            mc.options.guiScale().set(2);mc.resizeGui();mc.options.improvedTransparency().set(QUIET);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.particles().set(QUIET ? net.minecraft.server.level.ParticleStatus.MINIMAL : net.minecraft.server.level.ParticleStatus.ALL);
            ClientConfig.MUSIC.set(true);ClientConfig.MUSIC_VOLUME.set(.8);ClientConfig.ATMOSPHERE.set(1D);ClientConfig.LOW_FLASH.set(QUIET);
            server.execute(()->{
                server.setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);
                var stale=new ArrayList<net.minecraft.world.entity.Entity>();for(var e:server.getLevel(net.minecraft.world.level.Level.END).getAllEntities())if(e instanceof DevourerEntity||e instanceof SummoningRitual||e instanceof CosmicHazard||e instanceof DevourerSegment||e instanceof LaserVolleyEntity)stale.add(e);stale.forEach(net.minecraft.world.entity.Entity::discard);
                var p=server.getPlayerList().getPlayer(id);p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();
                p.teleportTo(server.getLevel(net.minecraft.world.level.Level.END),ANCHOR.x,ANCHOR.y,ANCHOR.z,Set.of(),0,0,true);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,DevourerMod.COSMIC_WORM.toStack());
            });
        }
        if(scene==25 && !mc.gui.hud.isHidden()){mc.gui.hud.toggle();hidHud=true;}
        if(scene==30)server.execute(()->DevourerEntity.trySummon(server.getLevel(net.minecraft.world.level.Level.END),server.getPlayerList().getPlayer(id)));
        Vec3 mouth = SummoningRitual.arrivalPosition(mc.level,ANCHOR);
        if(scene==40)server.execute(()->camera(server.getPlayerList().getPlayer(id),ANCHOR.add(5,4,-9),ANCHOR.add(0,5,0)));
        if(scene==107)server.execute(()->camera(server.getPlayerList().getPlayer(id),ANCHOR.add(26,21,-25),ANCHOR.add(0,25,21)));
        if(scene==90)capture(mc,"01-floating-worm");
        if(scene==147)server.execute(()->camera(server.getPlayerList().getPlayer(id),mouth.add(22,-24,-56),mouth));
        if(scene==399)server.execute(()->camera(server.getPlayerList().getPlayer(id),mouth.add(47,-23,-43),mouth.add(0,-2,0)));
        if(scene==220)capture(mc,"02-fracture");
        if(scene==350)capture(mc,"03-cosmos");
        if(scene==425)capture(mc,"04-open-sky");
        if(scene==455)server.execute(()->{for(var e:server.getLevel(net.minecraft.world.level.Level.END).getAllEntities())if(e instanceof DevourerEntity head)boss=head;});
        if(scene==490)capture(mc,"05-arrival-title");
        if(scene>=44 && scene<=524)frame(mc,"entry",scene-44);
        if(scene==525 && hidHud)mc.gui.hud.toggle();
        if(scene==530)audioState(mc,"before-pause");
        if(scene==550){pauseAt=System.nanoTime();mc.pauseGame(false);}
        if(scene==580)audioState(mc,"after-resume");
        if(scene==620)server.execute(()->boss.announce(2));
        if(scene==665)capture(mc,"06-gradient-quote");
        if(scene==710)server.execute(()->{
            var p=server.getPlayerList().getPlayer(id);
            Vec3 ground = new Vec3(12,p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,12,6)+1,6);
            camera(p,ground,ground.add(0,45,1));
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,net.minecraft.world.item.Items.IRON_SWORD.getDefaultInstance());
            boss.setHealth(boss.getMaxHealth()*.6F);
        });
        for(var e:mc.level.entitiesForRendering()){
            if(e instanceof LaserVolleyEntity volley && volley.allBeams().size()==2 && volley.allBeams().stream().anyMatch(LaserPatterns.Beam::big)){
                sawLaserGuide|=volley.age()<volley.warning();sawLaserFire|=volley.firing(0,volley.age());
            }
            if(e instanceof CosmicHazard fx){
                if(checkView && controlProbe==0) {
                    if(fx.kind()==CosmicHazard.CRACK && fx.age()<12)currentBeat=Math.max(currentBeat,(int)fx.direction().x);
                    if(fx.kind()==CosmicHazard.PHASE_BREAK && fx.age()<13)currentBeat=4;
                }
                if(combatExitAt!=0 && scene-combatExitAt<81 && fx.kind()==CosmicHazard.DASH_BITE && fx.phaseTwoWake())riftBite=true;
                if(combatExitAt!=0 && scene-combatExitAt>253 && fx.kind()==CosmicHazard.BURST)sawFireImpact=true;
                if(fx.kind()==CosmicHazard.ARRIVAL_RIFT){
                    sawMouth=true;sawClosing |= fx.lifetime()<CosmicHazard.ARRIVAL_MAX_TICKS;
                    if(fx.position().distanceToSqr(mouth)>1)throw new IllegalStateException("Mismatched arrival mouth");
                }
                if(fx.kind()==CosmicHazard.PHASE_BREAK)sawBurst=true;
                if(fx.kind()==CosmicHazard.CRACK)crackBeats.add((int)fx.direction().x);
                if(phaseTwoAt>0 && fx.kind()==CosmicHazard.CHARGE_BURST)sawPhaseCharge=true;
                if(phaseTwoAt>0 && combatExitAt==0 && fx.kind()==CosmicHazard.RIFT && fx.age()<5) {
                    double horizontal = fx.position().subtract(mc.player.position()).horizontalDistance();
                    if (Math.abs(horizontal-30)<1 && Math.abs(fx.getY()-mc.player.getEyeY()-10)<1) {
                        combatExitAt=scene;
                        Vec3 exit=fx.position();
                        server.execute(()->{var p=server.getPlayerList().getPlayer(id);camera(p,p.position(),exit);});
                    }
                }
            }
            if(e instanceof DevourerSegment tail && tail.isTail() && tail.owner()!=null && tail.owner().behindArrivalMouth(tail.position()))sawHiddenTail=true;
            if(!(e instanceof DevourerEntity head) || scene<=710 || phaseTwoAt!=0)continue;
            if(head.phase()==DevourerEntity.Phase.TRANSITION){
                if(firstTransition==0)firstTransition=scene;
                Vec3 center=head.transitionCenter();
                if(!intakeView){
                    intakeView=true;
                    checkView=true;
                    server.execute(()->camera(server.getPlayerList().getPlayer(id),center.add(26,-37,-34),center.add(0,-5,0)));
                }
                if(steps.add(head.transitionStep()))capture(mc,"transition-"+head.transitionStep());
            }
            if(head.phaseTwo()){phaseTwoAt=scene;System.out.println("DEVOURER_CINEMATIC transition=completed scene="+scene);}
        }
        if(firstTransition>0 && (phaseTwoAt==0 || scene-phaseTwoAt<=48))frame(mc,"phase",scene-firstTransition);
        if(phaseTwoAt>0){
            int dt=scene-phaseTwoAt;
            if(dt==40){capture(mc,"07-phase-two-quote");audioState(mc,"phase-two");}
            if(dt==55)server.execute(()->boss.setHealth(boss.getMaxHealth()*.23F));
            if(combatExitAt==0 && dt>1000)throw new IllegalStateException("Phase-two maelstrom exit not seen");
            if(combatExitAt==0)return;
            int afterExit=scene-combatExitAt;
            if(afterExit==9)mc.options.keyLeft.setDown(true);
            if(afterExit==39)mc.options.keyLeft.setDown(false);
            if(afterExit<=80)frame(mc,"player",afterExit);
            if(afterExit==94)server.execute(()->{
                boss.setNoAi(true);boss.announce(4);var p=server.getPlayerList().getPlayer(id);
                Vec3 center=projectileStage(p).add(0,-29,0);camera(p,center.add(55,28,85),center);
                var beams=new ArrayList<>(LaserPatterns.combat(LaserPatterns.Pattern.GRID,net.minecraft.util.RandomSource.create(9),new Vec3(0,1.62,0)));
                Vec3 muzzle=new Vec3(-30,4,-16), direction=new Vec3(1,.025,.33).normalize();
                beams.add(new LaserPatterns.Beam(muzzle,direction,140,4));
                var volley=LaserVolleyEntity.spawn(boss,center,List.of(beams),60,0,-1,0,muzzle,direction);boss.trackVolley(volley);
                System.out.println("DEVOURER_CINEMATIC grid_beams="+beams.size());
            });
            if(afterExit==134)capture(mc,"08-readable-warning");
            if(afterExit==160)capture(mc,"09-readable-beams");
            if(afterExit>=101 && afterExit<=179)frame(mc,"laser",afterExit-101);
            if(afterExit==185)server.execute(()->{
                var p=server.getPlayerList().getPlayer(id);Vec3 center=projectileStage(p),axis=new Vec3(1,0,0);
                camera(p,center.add(0,2,31),center);boss.setPermanentlyInvulnerable(true);boss.announce(0);
                var normal=new LaserPatterns.Beam(new Vec3(-18,5,0),axis,36,0);
                var heavy=new LaserPatterns.Beam(new Vec3(-18,-4,0),axis,36,4);
                boss.trackVolley(LaserVolleyEntity.spawn(boss,center,List.of(List.of(normal,heavy)),32,0,-1,0,heavy.origin(),axis));
            });
            if(afterExit>=189 && afterExit<=244)frame(mc,"laser-types",afterExit-189);
            if(afterExit==251)server.execute(()->{
                var p=server.getPlayerList().getPlayer(id);Vec3 center=projectileStage(p);
                camera(p,center.add(0,2,18),center);
                var cow=net.minecraft.world.entity.EntityTypes.COW.create(p.level(),net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                cow.setNoGravity(true);cow.setNoAi(true);cow.setPos(center.add(4,0,0));
                p.level().addFreshEntity(cow);impactTarget=cow;
                boss.fireball(center.add(-14,.8,0),new Vec3(.85,0,0));
            });
            if(afterExit>=254 && afterExit<=321)frame(mc,"fireball",afterExit-254);
            if(afterExit==323)server.execute(()->{
                if(!impactTarget.hasEffect(DevourerMod.GODSLAYER_BURN))throw new IllegalStateException("Missing impact burn");
                impactTarget.discard();
            });
            if(afterExit==327)mc.reloadResourcePacks().thenRun(()->System.out.println("DEVOURER_CINEMATIC reload=complete"));
            if(afterExit==386){checkView=false;audioState(mc,"after-reload");server.execute(()->boss.discard());}
            if(afterExit==436){
                for(var e:mc.level.entitiesForRendering())if(e instanceof CosmicHazard fx && (fx.kind()==CosmicHazard.ARRIVAL_RIFT || fx.kind()==CosmicHazard.VORTEX || fx.kind()==CosmicHazard.PHASE_BREAK))throw new IllegalStateException("Cinematic outlived boss");
                if(!sawMouth || !sawClosing || !sawHiddenTail || !sawBurst || steps.size()!=4 || !crackBeats.equals(Set.of(1,2,3)))
                    throw new IllegalStateException("Missing cinematic handoff: mouth="+sawMouth+" close="+sawClosing+" rearBody="+sawHiddenTail+" burst="+sawBurst+" steps="+steps+" cracks="+crackBeats);
                String shader="off";
                if(Boolean.getBoolean("devourer.qaShader")){
                    if(!net.neoforged.fml.ModList.get().isLoaded("sodium"))throw new IllegalStateException("Missing Sodium");
                    shader=RemoteSmokeTest.activeShaderPack();
                }
                if(QUIET && (!mc.gameRenderer.useImprovedTransparency() || !ClientConfig.LOW_FLASH.get()
                        || mc.options.particles().get()!=net.minecraft.server.level.ParticleStatus.MINIMAL))
                    throw new IllegalStateException("Low-flash/minimal-particle transparency settings were not active");
                System.out.println("DEVOURER_VIEW fovSamples="+fovSamples+" angleSamples="+angleSamples+" maxFovOffset="+maxFovOffset
                        +" maxAngleOffset="+maxAngleOffset+" phaseCharge="+sawPhaseCharge+" combatExit="+combatExitAt+" hudVisible="+!mc.gui.hud.isHidden());
                if(!mc.options.getCameraType().isFirstPerson() || mc.gui.hud.isHidden() || !sawPhaseCharge || fovSamples<50 || angleSamples<50)
                    throw new IllegalStateException("First-person capture did not cover the fight");
                System.out.println("DEVOURER_IMPACT beats="+Arrays.toString(beatFov)+" dashFov="+dashFov+" dashTilt="+dashTilt
                        +" recovered="+recoveredFov+"/"+recoveredTilt+" yaw="+maxYawOffset+" restSamples="+recoverySamples
                        +" breakReversals="+breakShake.count+" dashReversals="+passingShake.count+" aimChange="+aimChange);
                if(QUIET ? maxFovOffset>.001F || maxAngleOffset>.001F :
                        !(beatFov[0]>.45F && beatFov[1]>beatFov[0] && beatFov[2]>beatFov[1] && beatFov[3]>beatFov[2]
                        && dashFov>1 && dashTilt>.22F && maxFovOffset<=5.21F && maxAngleOffset<=1.44F
                        && maxYawOffset>.16F && maxYawOffset<.96F && breakShake.count>=3 && passingShake.count>=2))
                    throw new IllegalStateException("Unexpected first-person impact envelope");
                if(aimChange>.001F || recoverySamples<4 || recoveredFov>.001F || recoveredTilt>.001F)
                    throw new IllegalStateException("View did not settle after the phase-two dash");
                if(!sawLaserGuide || !sawLaserFire || !sawFireImpact)throw new IllegalStateException("Missing laser or fireball visual");
                capture(mc,"10-cleanup");System.out.println("DEVOURER_CINEMATIC completed=true shader="+shader+" lowFlash="+QUIET+" steps="+steps+" cracks="+crackBeats+" entryTail=true exitBurst=true music="+BossMusic.activeStage()+" muted="+mc.options.getFinalSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER));
            }
            // Lock an ordinary attack on the real player, then watch the bite from the flank.
            Vec3 mark=new Vec3(0,145,0);
            if(afterExit==437)server.execute(()->{
                var p=server.getPlayerList().getPlayer(id);
                camera(p,mark,mark.add(-32,3,0));
                var head=new DevourerEntity(DevourerMod.BOSS.get(),p.level());
                head.setPos(mark.add(-32,-1,0));head.motion(new Vec3(1,0,0));head.setYRot(-90);
                head.combatPhase(DevourerEntity.Phase.AGGRESSIVE);
                p.level().addFreshEntity(head);boss=head;
            });
            if(afterExit==445)server.execute(()->{
                var p=server.getPlayerList().getPlayer(id);
                if(boss.committedDash()==null)throw new IllegalStateException("Ordinary side view missed the route lock");
                camera(p,mark.add(6,16,23),mark.add(-8,2,0));
            });
            if(afterExit>=447 && afterExit<=511){
                measureOrdinary=true;
                int n=afterExit-447;
                frame(mc,"ordinary-dash",n);
                for(var e:mc.level.entitiesForRendering()){
                    if(e instanceof DevourerEntity head && !head.phaseTwo()){
                        if(ordinaryLaunch<0 && head.chargeTell()==2 && head.dashLight(1)>.1)ordinaryLaunch=n;
                        if(ordinaryLaunch>=0 && head.jawOpening(1)<0)ordinaryClosed=true;
                    }
                    if(ordinaryBite<0 && e instanceof CosmicHazard fx && fx.kind()==CosmicHazard.DASH_BITE && !fx.phaseTwoWake())ordinaryBite=n;
                }
            }
            if(afterExit==513){
                measureOrdinary=false;
                if(ordinaryLaunch<0 || ordinaryBite<ordinaryLaunch || !ordinaryClosed || !riftBite)
                    throw new IllegalStateException("Missing dash action: "+ordinaryLaunch+"/"+ordinaryBite+"/"+ordinaryClosed+"/"+riftBite);
                if(QUIET ? ordinaryShake>.001F : ordinaryShake<.04F)throw new IllegalStateException("Missing ordinary dash camera control");
                System.out.println("DEVOURER_DASH launchFrame="+ordinaryLaunch+" biteFrame="+ordinaryBite+" jawClosed=true riftBite=true ordinaryShake="+ordinaryShake);
                server.execute(()->{boss.setNoAi(true);boss.chargeTell(0);boss.enterPhaseTwo();});
            }
            if(afterExit==545 || afterExit==571){
                controlProbe=afterExit==545 ? 1 : 2;controlSamples=0;controlFov=controlTilt=0;
                checkView=true;
                mc.options.setCameraType(controlProbe==1 ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
                if(controlProbe==2){
                    savedFovScale=mc.options.fovEffectScale().get();savedTiltScale=mc.options.damageTiltStrength().get();
                    mc.options.fovEffectScale().set(0D);mc.options.damageTiltStrength().set(0D);
                }
                server.execute(()->boss.effect(CosmicHazard.PHASE_BREAK,server.getPlayerList().getPlayer(id).getEyePosition().add(0,0,8),new Vec3(0,0,1),18));
            }
            if(afterExit==568 || afterExit==594){
                if(controlSamples<10 || controlFov>.001F || controlTilt>.001F)throw new IllegalStateException("Unexpected camera motion in control "+controlProbe);
                System.out.println("DEVOURER_VIEW_CONTROL kind="+controlProbe+" samples="+controlSamples+" fov="+controlFov+" tilt="+controlTilt);
                checkView=false;
                if(controlProbe==2){
                    mc.options.fovEffectScale().set(savedFovScale);mc.options.damageTiltStrength().set(savedTiltScale);
                    server.execute(()->boss.discard());mc.stop();
                }
            }
        }
        if(scene>2900)throw new IllegalStateException("Cinematic transition never completed");
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void beforeFov(ViewportEvent.ComputeFov event) {
        if(checkView)originalFov=event.getFOV();
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void afterFov(ViewportEvent.ComputeFov event) {
        if(!checkView)return;
        float offset=Math.abs(event.getFOV()-originalFov);
        if(controlProbe!=0){controlSamples++;controlFov=Math.max(controlFov,offset);return;}
        fovSamples++;maxFovOffset=Math.max(maxFovOffset,offset);
        if(currentBeat>0)beatFov[currentBeat-1]=Math.max(beatFov[currentBeat-1],offset);
        if(dashWindow(34,55))dashFov=Math.max(dashFov,offset);
        if(dashWindow(58,65)){recoverySamples++;recoveredFov=Math.max(recoveredFov,offset);}
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void beforeAngles(ViewportEvent.ComputeCameraAngles event) {
        if(checkView || measureOrdinary){
            originalYaw=event.getYaw();originalPitch=event.getPitch();originalRoll=event.getRoll();
            var player=Minecraft.getInstance().player;playerYaw=player.getYRot();playerPitch=player.getXRot();
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void afterAngles(ViewportEvent.ComputeCameraAngles event) {
        if(!checkView && !measureOrdinary)return;
        var player=Minecraft.getInstance().player;
        aimChange=Math.max(aimChange,Math.max(Math.abs(player.getYRot()-playerYaw),Math.abs(player.getXRot()-playerPitch)));
        float signedYaw=event.getYaw()-originalYaw, yaw=Math.abs(signedYaw);
        float angle=Math.max(yaw,Math.max(Math.abs(event.getPitch()-originalPitch),Math.abs(event.getRoll()-originalRoll)));
        if(measureOrdinary){ordinaryShake=Math.max(ordinaryShake,yaw);return;}
        if(controlProbe!=0){controlTilt=Math.max(controlTilt,angle);return;}
        angleSamples++;maxAngleOffset=Math.max(maxAngleOffset,angle);maxYawOffset=Math.max(maxYawOffset,yaw);
        if(currentBeat==4)breakShake.sample(signedYaw);
        if(dashWindow(34,55))passingShake.sample(signedYaw);
        if(dashWindow(34,55))dashTilt=Math.max(dashTilt,angle);
        if(dashWindow(58,65))recoveredTilt=Math.max(recoveredTilt,angle);
    }
    private static boolean dashWindow(int from,int to){return combatExitAt!=0 && scene-combatExitAt>=from && scene-combatExitAt<=to;}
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
    private static Vec3 projectileStage(ServerPlayer player) {
        // Other scenarios reuse the isolated world and may leave an elevated End stone arena.
        int floor=player.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,0,0);
        return new Vec3(0,Math.max(111,floor+55),0);
    }
    private static void camera(ServerPlayer p,Vec3 position,Vec3 target){Vec3 d=target.subtract(position.add(0,p.getEyeHeight(),0));p.teleportTo(p.level(),position.x,position.y,position.z,Set.of(),(float)Math.toDegrees(Math.atan2(-d.x,d.z)),(float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance())),true);}
    private static void capture(Minecraft mc,String name){Screenshot.grab(mc.gameDirectory,"fix-"+name+".png",mc.gameRenderer.mainRenderTarget(),1,message->System.out.println("DEVOURER_CINEMATIC_SCREENSHOT "+name));}
    private static void frame(Minecraft mc,String sequence,int tick){
        Screenshot.grab(mc.gameDirectory,frameFolder+"/cinema-"+sequence+"-"+String.format(Locale.ROOT,"%04d",tick)+".png",mc.gameRenderer.mainRenderTarget(),QUIET ? 2 : 1,m->{});
    }
}
