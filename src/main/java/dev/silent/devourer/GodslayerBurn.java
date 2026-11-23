package dev.silent.devourer;

import net.minecraft.server.level.ServerLevel;
import dev.silent.devourer.combat.DevourerDamage;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** The latest fireball refreshes a single five-second burn at its own strength. */
public final class GodslayerBurn extends MobEffect {
    private static final String DAMAGE = "wsdog:burn_damage";
    public static void apply(LivingEntity entity, float damage) {
        entity.getPersistentData().putFloat(DAMAGE, damage);
        entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(DevourerMod.GODSLAYER_BURN, 100, 0));
    }
    public GodslayerBurn() { super(MobEffectCategory.HARMFUL, 0xA75AE9); }
    @Override public boolean shouldApplyEffectTickThisTick(int ticks, int amplifier) { return ticks % 10 == 0; }
    @Override public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        float damage = entity.getPersistentData().getFloatOr(DAMAGE, BossConfig.BURN_DAMAGE.get().floatValue());
        if (DevourerDamage.hurt(level, entity, entity.damageSources().magic(), damage)) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.WITCH,entity.getX(),entity.getY()+entity.getBbHeight()*.42,
                    entity.getZ(),4,entity.getBbWidth()*.35,.17,entity.getBbWidth()*.35,.035);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SMALL_FLAME,entity.getX(),entity.getY()+.16,
                    entity.getZ(),2,entity.getBbWidth()*.22,.08,entity.getBbWidth()*.22,.018);
        }
        return true;
    }
}
