package dev.silent.devourer.mixin;

import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Raise only the storage limit; no other entity's base health is changed. */
@Mixin(RangedAttribute.class)
public interface HealthAttributeAccess {
    @Accessor("maxValue") double wsdog$maximum();
    @Mutable @Accessor("maxValue") void wsdog$maximum(double value);
}
