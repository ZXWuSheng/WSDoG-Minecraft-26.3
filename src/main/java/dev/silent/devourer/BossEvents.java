package dev.silent.devourer;

import dev.silent.devourer.entity.DevourerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

public final class BossEvents {
    private static final java.util.Set<DevourerEntity> BATTLES = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private static final java.util.Set<dev.silent.devourer.entity.SummoningRitual> RITUALS = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    public static void track(dev.silent.devourer.entity.SummoningRitual ritual) { RITUALS.add(ritual); }
    public static void track(DevourerEntity boss) { BATTLES.add(boss); }
    public static boolean hasEncounter(ServerLevel level) {
        // New entities may not enter getAllEntities() until the current tick ends.
        return RITUALS.stream().anyMatch(e -> e.level() == level && !e.isRemoved())
                || BATTLES.stream().anyMatch(e -> e.level() == level && !e.isRemoved());
    }

    public static void incomingDamage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if(event.getEntity() instanceof DevourerEntity boss)
            event.setAmount(event.getAmount()*boss.currentPartDamageMultiplier());
    }

    public static void armorWear(net.neoforged.neoforge.event.entity.living.ArmorHurtEvent event) {
        if(event.getEntity().level().isClientSide() || !(event.getEntity() instanceof net.minecraft.world.entity.player.Player)
                || !(event.getDamageSource().getEntity() instanceof DevourerEntity))return;
        float limit=BossConfig.ARMOR_WEAR_LIMIT.get().floatValue();
        for(var slot:event.getArmorMap().keySet())event.setNewDamage(slot,Math.min(event.getNewDamage(slot),limit));
    }

    public static void maintainBattles(net.neoforged.neoforge.event.tick.LevelTickEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % 5 != 0) return;
        // Renewal must not depend on the entity ticking: entering a loading chunk
        // can suspend that entity before its next renewal.
        BATTLES.removeIf(Entity::isRemoved);
        RITUALS.removeIf(Entity::isRemoved);
        for(var ritual:java.util.List.copyOf(RITUALS))if(ritual.level()==level)ritual.renew();
        for (var boss : java.util.List.copyOf(BATTLES))
            if (boss.level() == level) boss.refreshBattleChunks(level);
    }

    public static void onEntityLeave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if(event.getEntity() instanceof dev.silent.devourer.entity.SummoningRitual ritual&&ritual.isRemoved()){ritual.release();RITUALS.remove(ritual);}
        // This event also fires on a tracking visibility change. Crossing into a
        // loading chunk is not an actual removal and must not destroy the battle.
        if (event.getEntity() instanceof DevourerEntity boss && boss.isRemoved()) { boss.clearSegments(); BATTLES.remove(boss); }
        // The dragon has a custom 200-tick death animation. Reward at the actual
        // KILLED removal, not at damage or phase-change events that may repeat.
        if (event.getEntity() instanceof EnderDragon dragon
                && dragon.getRemovalReason() == Entity.RemovalReason.KILLED) {
            dropDragonReward(level, dragon);
        }
    }

    public static void dropDragonReward(ServerLevel level, EnderDragon dragon) {
        DragonRewards.finish(level, dragon);
    }

    private BossEvents() {}
}
