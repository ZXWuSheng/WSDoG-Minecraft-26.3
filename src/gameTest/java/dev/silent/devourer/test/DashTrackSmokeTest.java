package dev.silent.devourer.test;

import dev.silent.devourer.ClientConfig;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.entity.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;

/** Short, silent visual fixtures; real launch timing is covered by DashTrackGameTest. */
final class DashTrackSmokeTest {
    private static int tick;
    private static DevourerEntity boss;
    static void tick(Minecraft mc) {
        if(mc.player==null||mc.getSingleplayerServer()==null||mc.isPaused())return;
        tick++;var server=mc.getSingleplayerServer();var id=mc.player.getUUID();
        if(tick==1) {
            mc.options.guiScale().set(2);mc.resizeGui();mc.options.improvedTransparency().set(false);
            ClientConfig.LOW_FLASH.set(false);ClientConfig.ATMOSPHERE.set(.5);
            server.execute(()->{
                var stale=new ArrayList<net.minecraft.world.entity.Entity>();
                for(var e:server.overworld().getAllEntities())if(e instanceof DevourerEntity||e instanceof DevourerSegment||e instanceof CosmicHazard||e instanceof LaserVolleyEntity||e instanceof SummoningRitual)stale.add(e);
                stale.forEach(net.minecraft.world.entity.Entity::discard);
                var p=server.getPlayerList().getPlayer(id);p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();
                camera(p,new Vec3(12,93,-40),new Vec3(12,85,0));
                boss=new DevourerEntity(DevourerMod.BOSS.get(),server.overworld());boss.setNoAi(true);boss.setPos(-28,82,0);server.overworld().addFreshEntity(boss);
            });
        }
        if(tick==80)server.execute(()->track(new Vec3(-28,82,0),new Vec3(100,0,0)));
        if(tick==100)capture(mc,"01-side");
        if(tick==140){ClientConfig.LOW_FLASH.set(true);mc.options.particles().set(net.minecraft.server.level.ParticleStatus.MINIMAL);mc.options.improvedTransparency().set(true);}
        if(tick==160)server.execute(()->track(new Vec3(-28,82,0),new Vec3(100,0,0)));
        if(tick==180)capture(mc,"02-lowflash-minimal-oit");
        if(tick==220)server.execute(()->{boss.setPos(0,122,0);camera(server.getPlayerList().getPlayer(id),new Vec3(30,88,-40),new Vec3(0,92,0));track(new Vec3(0,122,0),new Vec3(0,-65,0));});
        if(tick==240)capture(mc,"03-vertical");
        if(tick==280){ClientConfig.LOW_FLASH.set(false);mc.options.improvedTransparency().set(false);server.execute(()->{boss.setPos(0,82,-40);camera(server.getPlayerList().getPlayer(id),new Vec3(0,84,30),new Vec3(0,85,-40));track(new Vec3(0,82,-40),new Vec3(0,0,120));});}
        if(tick==300)capture(mc,"04-head-on");
        if(tick==340)server.execute(()->{boss.setPos(-120,82,0);camera(server.getPlayerList().getPlayer(id),new Vec3(12,93,-40),new Vec3(12,85,0));track(new Vec3(-120,82,0),new Vec3(240,0,0));});
        if(tick==360)capture(mc,"05-offscreen-origin");
        if(tick==400)server.execute(()->boss.discard());
        if(tick==430){
            for(var e:mc.level.entitiesForRendering())if(e instanceof CosmicHazard fx&&fx.kind()==CosmicHazard.DASH_TRACK)throw new IllegalStateException("Leaked warning track");
            capture(mc,"06-cleanup");System.out.println("WSDOG_DASH_CLIENT completed=true master="+mc.options.getFinalSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER));mc.stop();
        }
    }
    private static void track(Vec3 origin,Vec3 displacement) { boss.effect(CosmicHazard.DASH_TRACK,origin,displacement,43).dashWarning(35); }
    private static void capture(Minecraft mc,String tag){Screenshot.grab(mc.gameDirectory,"dash-track-"+tag+".png",mc.gameRenderer.mainRenderTarget(),1,m->{});System.out.println("WSDOG_DASH_CLIENT capture="+tag);}
    private static void camera(ServerPlayer p,Vec3 position,Vec3 target) {
        Vec3 delta=target.subtract(position.add(0,p.getEyeHeight(),0));
        float yaw=(float)Math.toDegrees(Math.atan2(-delta.x,delta.z)),pitch=(float)-Math.toDegrees(Math.atan2(delta.y,delta.horizontalDistance()));
        p.teleportTo(p.level(),position.x,position.y,position.z,java.util.Set.of(),yaw,pitch,true);
    }
}
