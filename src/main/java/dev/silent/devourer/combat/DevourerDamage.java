package dev.silent.devourer.combat;

import net.minecraft.server.level.ServerLevel;
import dev.silent.devourer.entity.DevourerEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import java.util.List;

/** One clock on the victim covers the worm, its projectiles and a burn that outlives its source. */
public final class DevourerDamage {
    public static final int INTERVAL = 20;
    private static final String NEXT_HIT = "wsdog:next_damage_tick";

    public static List<LivingEntity> victims(ServerLevel level, AABB bounds) {
        return level.getEntitiesOfClass(LivingEntity.class, bounds.inflate(1e-6), DevourerDamage::eligible);
    }

    private static boolean eligible(LivingEntity victim) {
        return victim.isAlive() && !victim.isSpectator() && !(victim instanceof DevourerEntity)
                && !(victim instanceof ArmorStand) && !(victim instanceof Player player && player.isCreative());
    }

    public static boolean hurt(ServerLevel level, LivingEntity victim, DamageSource source, float amount) {
        if (amount <= 0 || !eligible(victim)) return false;
        long now = level.getServer().overworld().getGameTime();
        var data = victim.getPersistentData();
        long next = data.getLongOr(NEXT_HIT, now);
        if (next > now && next - now <= INTERVAL) return false;

        float health = victim.getHealth(), absorption = victim.getAbsorptionAmount();
        boolean damaged = false;
        // Reserve before entering mod damage callbacks, which can cause another hit on this thread.
        data.putLong(NEXT_HIT, now + INTERVAL);
        try {
            damaged = victim.hurtServer(level, source, amount)
                    && (victim.getHealth() != health || victim.getAbsorptionAmount() != absorption);
            return damaged;
        } finally {
            if (!damaged) data.remove(NEXT_HIT);
        }
    }

    private DevourerDamage() {}
}
