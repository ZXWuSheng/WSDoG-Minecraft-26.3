package dev.silent.devourer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Five-second cosmic flame; refreshing it never stacks its level. */
public final class GodslayerBurn extends MobEffect {
    private static final String DAMAGE = "wsdog:burn_damage";
    public static void apply(LivingEntity entity, float damage) {
        float previous = entity.hasEffect(DevourerMod.GODSLAYER_BURN) ? entity.getPersistentData().getFloatOr(DAMAGE, 0) : 0;
        entity.getPersistentData().putFloat(DAMAGE, Math.max(previous, damage));
        entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(DevourerMod.GODSLAYER_BURN, 100, 0));
    }
    public GodslayerBurn() { super(MobEffectCategory.HARMFUL, 0xA75AE9); }
    @Override public boolean shouldApplyEffectTickThisTick(int ticks, int amplifier) { return ticks % 10 == 0; }
    @Override public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        entity.hurtServer(level, entity.damageSources().magic(), entity.getPersistentData().getFloatOr(DAMAGE, BossConfig.BURN_DAMAGE.get().floatValue())); return true;
    }
}
