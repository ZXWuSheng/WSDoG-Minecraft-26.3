package dev.silent.devourer.test;

import dev.silent.devourer.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

final class DragonRewardGameTest {
    static void run(GameTestHelper h) {
        var level=h.getLevel();var killer=DevourerGameTests.player(h,"dragon-killer",new Vec3(100,90,100),false);
        var bystander=DevourerGameTests.player(h,"dragon-bystander",new Vec3(120,90,100),true);
        double original=BossConfig.DRAGON_DROP_CHANCE.get();
        BossConfig.DRAGON_DROP_CHANCE.set(0D);
        var failed=dragon(killer);failed.kill(level);
        h.assertTrue(count(killer)==0,"Zero chance awarded a summon");
        BossConfig.DRAGON_DROP_CHANCE.set(1D);BossEvents.dropDragonReward(level,failed);
        h.assertTrue(count(killer)==0,"Failed roll was retried");
        var first=dragon(killer);first.kill(level);BossEvents.dropDragonReward(level,first);
        h.assertTrue(count(killer)==1&&count(bystander)==0,"Reward did not go once to credited killer");
        var second=dragon(killer);second.kill(level);
        h.assertTrue(count(killer)==2,"Repeat dragon defeat did not award a summon");
        int expected=2;
        BossConfig.DRAGON_DROP_CHANCE.set(.25);
        for(int seed=1;seed<=24;seed++) {
            var d=dragon(killer);d.getRandom().setSeed(seed*1234567L);
            boolean award=d.getRandom().nextDouble()<.25;d.getRandom().setSeed(seed*1234567L);
            if(award)expected++;d.kill(level);
            h.assertTrue(count(killer)==expected,"25 percent threshold mismatch for deterministic sample "+seed);
        }
        BossConfig.DRAGON_DROP_CHANCE.set(1D);
        var unloaded=dragon(killer);unloaded.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        h.assertTrue(count(killer)==expected,"Unloading awarded a summon");
        level.getGameRules().set(GameRules.MOB_DROPS,false,level.getServer());
        dragon(killer).kill(level);
        h.assertTrue(count(killer)==expected,"Mob drops rule was ignored");
        level.getGameRules().set(GameRules.MOB_DROPS,true,level.getServer());
        for(int i=0;i<36;i++)killer.getInventory().setItem(i,new ItemStack(Items.STONE,64));
        var full=dragon(killer);full.kill(level);
        ItemEntity dropped=null;
        for(var e:level.getAllEntities())if(e instanceof ItemEntity item&&item.getItem().is(DevourerMod.COSMIC_WORM.get())){h.assertTrue(dropped==null,"Duplicate ground rewards");dropped=item;}
        h.assertTrue(dropped!=null&&dropped.position().distanceTo(killer.position().add(0,.1,0))<.001,"Full inventory reward was not at killer's feet");
        dropped.discard();killer.getInventory().setItem(0,ItemStack.EMPTY);
        var natural=dragon(killer);natural.setHealth(0);
        h.runAfterDelay(205,()->{
            h.assertTrue(natural.isRemoved()&&count(killer)==1,"Natural death lost player credit after 200 ticks");
            BossEvents.dropDragonReward(level,natural);h.assertTrue(count(killer)==1,"Natural death awarded twice");
            // Death during the animation queues the reward, instead of losing it on respawn.
            killer.setHealth(0);var pendingDragon=dragon(killer);pendingDragon.kill(level);
            var world=level.getServer().overworld();var pending=world.getData(DevourerMod.PENDING_DRAGON_REWARDS);
            h.assertTrue(pending.getOrDefault(killer.getUUID().toString(),0)==1,"Unavailable killer reward not queued");
            var codec=com.mojang.serialization.Codec.unboundedMap(com.mojang.serialization.Codec.STRING,com.mojang.serialization.Codec.INT);
            var encoded=codec.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,pending).getOrThrow();
            world.setData(DevourerMod.PENDING_DRAGON_REWARDS,codec.parse(com.mojang.serialization.JsonOps.INSTANCE,encoded).getOrThrow());
            killer.setHealth(20);killer.getInventory().setItem(1,ItemStack.EMPTY);DragonRewards.claimPending(killer);DragonRewards.claimPending(killer);
            h.assertTrue(count(killer)==2&&!world.getData(DevourerMod.PENDING_DRAGON_REWARDS).containsKey(killer.getUUID().toString()),"Pending reward not delivered exactly once");
            BossConfig.DRAGON_DROP_CHANCE.set(original);killer.discard();bystander.discard();
            System.out.println("WSDOG_REWARDS chance0_25_100=passed repeat=passed projectile_credit=passed inventory=passed full_at_feet=passed natural200=passed pending_roundtrip=passed cleanup=passed");h.succeed();
        });
    }
    private static EnderDragon dragon(ServerPlayer player) {
        var level=player.level();var d=new EnderDragon(EntityTypes.ENDER_DRAGON,level);d.setNoAi(true);d.setPos(player.position().add(20,3,0));level.addFreshEntity(d);
        var arrow=new Arrow(EntityTypes.ARROW,level);arrow.setOwner(player);
        d.hurt(level,d.head,level.damageSources().arrow(arrow,player),1);return d;
    }
    private static int count(ServerPlayer p){int n=0;for(int i=0;i<p.getInventory().getContainerSize();i++){var stack=p.getInventory().getItem(i);if(stack.is(DevourerMod.COSMIC_WORM.get()))n+=stack.getCount();}return n;}
}
