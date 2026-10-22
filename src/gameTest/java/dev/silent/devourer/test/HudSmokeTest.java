package dev.silent.devourer.test;

import dev.silent.devourer.*;
import dev.silent.devourer.client.DevourerHud;
import dev.silent.devourer.entity.*;
import net.minecraft.client.*;
import net.minecraft.world.level.GameType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import java.util.*;

/** Isolated, silent client exercise of the actual boss-bar render state. */
@EventBusSubscriber(modid="devourer_tests",value=Dist.CLIENT)
public final class HudSmokeTest {
    private static int scene;
    private static DevourerEntity boss;
    private static net.minecraft.server.level.ServerBossEvent alignmentReference;
    private static long pauseAt;
    private static float flowing, frozen=-1;
    private static float[] pausedMusic;
    private static String tabColors;
    static void tick(Minecraft mc){
        if(mc.player==null||mc.getSingleplayerServer()==null||mc.isPaused())return;
        scene++;var server=mc.getSingleplayerServer();var id=mc.player.getUUID();
        if(scene==1){
            scale(mc,2);ClientConfig.LOW_FLASH.set(false);ClientConfig.CUSTOM_BAR.set(true);ClientConfig.ATMOSPHERE.set(1D);
            server.execute(()->{
                server.setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);
                var stale=new ArrayList<net.minecraft.world.entity.Entity>();
                for(var e:server.overworld().getAllEntities())if(e instanceof DevourerEntity||e instanceof SummoningRitual||e instanceof CosmicHazard||e instanceof DevourerSegment||e instanceof LaserVolleyEntity)stale.add(e);
                stale.forEach(net.minecraft.world.entity.Entity::discard);
                var p=server.getPlayerList().getPlayer(id);p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();
                p.teleportTo(server.overworld(),19,83,31,Set.of(),130,8,true);
                alignmentReference=new net.minecraft.server.level.ServerBossEvent(UUID.randomUUID(),
                        net.minecraft.network.chat.Component.translatable("entity.minecraft.ender_dragon"),
                        net.minecraft.world.BossEvent.BossBarColor.PURPLE,net.minecraft.world.BossEvent.BossBarOverlay.PROGRESS);
                alignmentReference.addPlayer(p);
                boss=new DevourerEntity(DevourerMod.BOSS.get(),server.overworld());boss.setPos(0,78,15);boss.setNoAi(true);server.overworld().addFreshEntity(boss);
            });
        }
        if(scene==60)capture(mc,"01-full");
        if(scene==80)flowing=value("time");
        if(scene==100){require(value("time")>flowing,"Flow time did not advance");capture(mc,"02-flow");}
        if(scene==110)server.execute(()->boss.setHealth(boss.getMaxHealth()*.8F));
        if(scene==117){require(value("trail")>value("front"),"Damage trail missing");capture(mc,"03-hit-trail");}
        if(scene==160){require(Math.abs(value("front")-.8F)<.005F,"Health did not settle");capture(mc,"04-drained");}
        if(scene==180){pauseAt=System.nanoTime();mc.pauseGame(false);}
        if(scene==200)require(value("time")>frozen,"HUD did not resume");
        if(scene==220)server.execute(()->boss.combatPhase(DevourerEntity.Phase.TRANSITION));
        if(scene==250){require(value("style")>.5F,"Transition style missing");capture(mc,"05-transforming");}
        if(scene==290)server.execute(()->{boss.setHealth(boss.getMaxHealth()*.6F);boss.enterPhaseTwo();boss.combatPhase(DevourerEntity.Phase.ORBIT);});
        if(scene==310){pausedMusic=musicGains();require(pausedMusic[0]>.1F&&pausedMusic[1]>.1F,"Music did not overlap");frozen=-1;pauseAt=System.nanoTime();mc.pauseGame(false);}
        if(scene==340)capture(mc,"06-phase-two");
        if(scene==385)require(musicGains()[1]<0,"Outgoing soundtrack never stopped");
        if(scene==360)server.execute(()->{boss.setHealth(boss.getMaxHealth()*.2F);boss.enterPhaseTwo();});
        if(scene==410){require(value("style")>1.9F,"Critical style missing");capture(mc,"07-critical");}
        if(scene==430){scale(mc,3);ClientConfig.LOW_FLASH.set(true);}
        if(scene==480)capture(mc,"08-low-flash-gui3");
        if(scene==500){ClientConfig.LOW_FLASH.set(false);scale(mc,1);}
        if(scene==540)capture(mc,"09-gui1");
        if(scene==560)scale(mc,4);
        if(scene==600)capture(mc,"10-gui4");
        if(scene==620){scale(mc,2);mc.reloadResourcePacks().thenRun(()->System.out.println("DEVOURER_HUD reload=complete"));}
        if(scene==680)capture(mc,"11-reloaded");
        if(scene==700)server.execute(()->{boss.discard();alignmentReference.removeAllPlayers();});
        if(scene==740)Screenshot.grab(mc.gameDirectory,"hud-12-cleanup.png",mc.gameRenderer.mainRenderTarget(),1,m->{});
        if(scene==750)server.execute(()->server.getPlayerList().getPlayer(id).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,DevourerMod.TROPHY.toStack()));
        if(scene==770)Screenshot.grab(mc.gameDirectory,"hud-13-trophy-name.png",mc.gameRenderer.mainRenderTarget(),1,m->{});
        if(scene==790){
            var screen=new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player,mc.level.enabledFeatures(),false);mc.gui.setScreen(screen);
            try{var select=screen.getClass().getDeclaredMethod("selectTab",net.minecraft.world.item.CreativeModeTab.class);select.setAccessible(true);select.invoke(screen,net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getValue(DevourerMod.id("main")));}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        }
        if(scene==795)tabColors=tabColors();
        if(scene==810){require(!tabColors.equals(tabColors()),"Creative title glyph colors stayed cached");Screenshot.grab(mc.gameDirectory,"hud-14-creative-tab.png",mc.gameRenderer.mainRenderTarget(),1,m->{});mc.gui.setScreen(null);}
        if(scene==830){System.out.println("DEVOURER_HUD completed=true master="+mc.options.getFinalSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER));mc.stop();}
    }
    @SubscribeEvent public static void pausedFrame(RenderFrameEvent.Pre event){
        if(!Boolean.getBoolean("devourer.qaHud")||pauseAt==0)return;
        var mc=Minecraft.getInstance();double seconds=(System.nanoTime()-pauseAt)/1e9;
        if(seconds>1&&mc.isPaused()){
            if(frozen<0)frozen=value("time");
            require(value("time")==frozen,"HUD animated while game paused");
            if(pausedMusic!=null){float[] now=musicGains();require(Math.abs(now[0]-pausedMusic[0])<.04F&&Math.abs(now[1]-pausedMusic[1])<.04F,"Crossfade advanced while paused");}
        }
        if(seconds>2.5){require(frozen>=0,"Pause not observed");System.out.println("DEVOURER_HUD pause=frozen time="+frozen);mc.gui.setScreen(null);pauseAt=0;}
    }
    private static float value(String field){
        try{
            var f=DevourerHud.class.getDeclaredField("ANIMATIONS");f.setAccessible(true);var map=(Map<?,?>)f.get(null);
            require(!map.isEmpty(),"Custom HUD was not rendered");Object state=map.values().iterator().next();
            var v=state.getClass().getDeclaredField(field);v.setAccessible(true);return v.getFloat(state);
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    private static void require(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
    private static String tabColors(){
        var text=net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getValue(DevourerMod.id("main")).getDisplayName();
        var colors=new StringBuilder();text.getVisualOrderText().accept((index,style,codepoint)->{colors.append(style.getColor()).append(',');return true;});return colors.toString();
    }
    private static float[] musicGains(){
        try{float[] result={-1,-1};int i=0;for(String name:new String[]{"current","outgoing"}){var f=dev.silent.devourer.client.BossMusic.class.getDeclaredField(name);f.setAccessible(true);var track=f.get(null);if(track!=null){var g=track.getClass().getDeclaredField("gain");g.setAccessible(true);result[i]=g.getFloat(track);}i++;}return result;}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    private static void scale(Minecraft mc,int scale){mc.options.guiScale().set(scale);mc.resizeGui();}
    private static void capture(Minecraft mc,String tag){
        Screenshot.grab(mc.gameDirectory,"hud-"+tag+".png",mc.gameRenderer.mainRenderTarget(),1,m->{});
        System.out.println("DEVOURER_HUD scene="+tag+" front="+value("front")+" trail="+value("trail")+" style="+value("style")+" time="+value("time")+" fps="+mc.getFps());
    }
}
