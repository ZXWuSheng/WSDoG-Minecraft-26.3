package dev.silent.devourer.test;

import dev.silent.devourer.*;
import dev.silent.devourer.entity.*;
import dev.silent.devourer.combat.LaserPatterns;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.*;

/** Opt-in, test-JAR-only scene driven by the real dedicated server. */
@EventBusSubscriber(modid="devourer_tests")
public final class DedicatedScene {
    private static int scene;
    private static DevourerEntity boss;
    private static long clock,start;
    @SubscribeEvent public static void tick(ServerTickEvent.Post event){
        if(!Boolean.getBoolean("devourer.qaDedicated"))return;
        var server=event.getServer();var level=server.getLevel(net.minecraft.world.level.Level.END);
        if(server.getPlayerList().getPlayers().isEmpty()){scene=0;return;}
        var p=server.getPlayerList().getPlayers().getFirst();scene++;
        if(scene==1){
            var stale=new ArrayList<Entity>();for(var e:level.getAllEntities())if(e instanceof DevourerEntity||e instanceof DevourerSegment||e instanceof CosmicHazard||e instanceof SummoningRitual||e instanceof LaserVolleyEntity||e instanceof net.minecraft.world.entity.item.ItemEntity)stale.add(e);stale.forEach(Entity::discard);
            server.setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();
            p.teleportTo(level,22,90,50,java.util.Set.of(),0,0,true);
            camera(p,new Vec3(22,90,50),new Vec3(0,82,15));
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,DevourerMod.COSMIC_WORM.toStack());
            p.setItemSlot(EquipmentSlot.HEAD,DevourerMod.TROPHY.toStack());
            for(int x=-3;x<=3;x++)for(int z=9;z<=15;z++)level.setBlockAndUpdate(new net.minecraft.core.BlockPos(x,79,z),net.minecraft.world.level.block.Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            level.setBlockAndUpdate(new net.minecraft.core.BlockPos(0,80,12),DevourerMod.TROPHY_BLOCK.get().defaultBlockState());
            clock=level.getOverworldClockTime();start=level.getGameTime();
        }
        if(level.getOverworldClockTime()-clock!=level.getGameTime()-start)throw new IllegalStateException("Dedicated battle changed world clock");
        if(scene==20){camera(p,new Vec3(2,81,15),new Vec3(0,80.4,12));}
        if(scene==90){camera(p,new Vec3(22,90,50),new Vec3(0,82,15));DevourerEntity.trySummon(level,p);}
        if(scene==530){
            boss=null;for(var e:level.getAllEntities())if(e instanceof DevourerEntity b)boss=b;
            if(boss==null||boss.segments().size()!=25)throw new IllegalStateException("Network scene ritual failed");
            boss.setNoAi(true);boss.emerge(new Vec3(0,78,15),new Vec3(0,0,-1));
            camera(p,new Vec3(30,91,42),new Vec3(0,81,15));
        }
        if(scene==600){boss.damageCooldownTime=0;boss.segments().get(5).hurtServer(level,level.damageSources().playerAttack(p),100);}
        if(scene==650){
            camera(p,new Vec3(60,122,85),new Vec3(0,82,0));
            var groups=List.of(LaserPatterns.combat(LaserPatterns.Pattern.GRID,net.minecraft.util.RandomSource.create(145),new Vec3(0,1.62,0)));
            boss.trackVolley(LaserVolleyEntity.spawn(boss,new Vec3(0,82,0),groups,60,0,-1,0,Vec3.ZERO,new Vec3(0,0,1)));
        }
        if(scene==790){boss.setNoAi(false);boss.setHealth(boss.getMaxHealth()*.6F);camera(p,new Vec3(22,90,50),new Vec3(0,82,15));}
        if(scene>790&&scene<1700&&scene%10==0)camera(p,p.position(),boss.position().add(0,3,0));
        if(scene==1400&&(!boss.phaseTwo()||boss.isRemoved()))throw new IllegalStateException("Dedicated phase transition stalled");
        if(scene==1500)boss.setHealth(boss.getMaxHealth()*.2F);
        if(scene==1750){boss.damageCooldownTime=0;boss.hurtServer(level,level.damageSources().playerAttack(p),100000);}
        if(scene==2020){
            long trophies=0;for(var e:level.getAllEntities())if(e instanceof net.minecraft.world.entity.item.ItemEntity i&&i.getItem().is(DevourerMod.TROPHY.get()))trophies+=i.getItem().getCount();
            if(!boss.isRemoved()||boss.heldChunkCount()!=0||trophies!=1)throw new IllegalStateException("Dedicated cleanup/loot failed");
            System.out.println("WSDOG_DEDICATED completed=true ritual=410 parts=25 transition=passed trophy_only=1 clock_delta="+(level.getOverworldClockTime()-clock)+" game_delta="+(level.getGameTime()-start));
        }
        if(scene%100==0)System.out.println("WSDOG_DEDICATED scene="+scene+" mspt="+server.getAverageTickTimeNanos()/1e6);
    }
    private static void camera(ServerPlayer p,Vec3 pos,Vec3 target){var d=target.subtract(pos.add(0,p.getEyeHeight(),0));p.teleportTo(p.level(),pos.x,pos.y,pos.z,Set.of(),(float)Math.toDegrees(Math.atan2(-d.x,d.z)),(float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance())),true);}
}
