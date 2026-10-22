package dev.silent.devourer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import java.util.HashMap;
import java.util.UUID;

/** Last effective player hit gets one roll after the complete dragon death animation. */
public final class DragonRewards {
    private static final String CREDIT="wsdog:summon_killer",ROLLED="wsdog:summon_rewarded";
    public static void onDamage(LivingDamageEvent.Post event) {
        if(event.getEntity() instanceof EnderDragon dragon&&event.getHealthDamage()>0
                &&event.getSource().getEntity() instanceof ServerPlayer player)
            dragon.getPersistentData().putString(CREDIT,player.getUUID().toString());
    }
    public static void finish(ServerLevel level,EnderDragon dragon) {
        var data=dragon.getPersistentData();
        if(dragon.getRemovalReason()!=Entity.RemovalReason.KILLED||data.getBooleanOr(ROLLED,false)
                ||data.getBooleanOr("devourer_of_gods:summon_rewarded",false))return;
        data.putBoolean(ROLLED,true); // Failed rolls and disabled loot are final too.
        if(!level.getGameRules().get(GameRules.MOB_DROPS))return;
        UUID id;
        try{id=UUID.fromString(data.getStringOr(CREDIT,""));}catch(IllegalArgumentException ex){return;}
        if(dragon.getRandom().nextDouble()>=BossConfig.DRAGON_DROP_CHANCE.get())return;
        var player=level.getServer().getPlayerList().getPlayer(id);
        if(player!=null&&player.isAlive())give(player);
        else {
            // Logging out during the 200-tick death animation must not lose the reward.
            var overworld=level.getServer().overworld();
            var pending=new HashMap<>(overworld.getData(DevourerMod.PENDING_DRAGON_REWARDS));
            pending.merge(id.toString(),1,(a,b)->a==Integer.MAX_VALUE?a:a+b);
            overworld.setData(DevourerMod.PENDING_DRAGON_REWARDS,pending);
        }
    }
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if(event.getEntity() instanceof ServerPlayer player)claimPending(player);
    }
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if(event.getEntity() instanceof ServerPlayer player)claimPending(player);
    }
    public static void claimPending(ServerPlayer player) {
        var level=player.level().getServer().overworld();
        var pending=new HashMap<>(level.getData(DevourerMod.PENDING_DRAGON_REWARDS));
        Integer count=pending.remove(player.getUUID().toString());if(count==null)return;
        level.setData(DevourerMod.PENDING_DRAGON_REWARDS,pending);
        for(int i=0;i<count;i++)give(player);
    }
    private static void give(ServerPlayer player) {
        ItemStack reward=DevourerMod.COSMIC_WORM.toStack();
        // Inventory.add silently deletes excess items for creative players; check space first.
        if(player.getInventory().getFreeSlot()>=0)player.getInventory().add(reward);
        if(reward.isEmpty()){player.inventoryMenu.broadcastChanges();return;}
        var drop=new ItemEntity(player.level(),player.getX(),player.getY()+.1,player.getZ(),reward);
        drop.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        drop.setTarget(player.getUUID());drop.setDefaultPickUpDelay();drop.setExtendedLifetime();
        player.level().addFreshEntity(drop);
    }
    private DragonRewards(){}
}
