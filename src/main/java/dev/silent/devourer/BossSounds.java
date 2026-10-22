package dev.silent.devourer;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

/** Stable slots overridden by the user's original Calamity audio resource pack. */
public final class BossSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, DevourerMod.ID);
    public static final Supplier<SoundEvent> SPAWN = sound("spawn"), CHARGE = sound("charge"), RIFT_BUILD = sound("rift_build"),
            RIFT_OPEN = sound("rift_open"), FIREBALL = sound("fireball"), LASER_WARN = sound("laser_warn"),
            LASER_FIRE = sound("laser_fire"), DEATH = sound("death"), DEATH_IMPACT = sound("death_impact"), SEGMENT_BREAK = sound("segment_break"), ARMOR_HIT = sound("armor_hit");
    private static Supplier<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createFixedRangeEvent(DevourerMod.id(name), 128));
    }
    public static final Supplier<SoundEvent> LASER_BIG = sound("laser_big"), RIFT_CRACK = sound("rift_crack"), RIFT_BREAK = sound("rift_break");
    /** Use the struck part's visual center and the hostile slider for every body part. */
    public static void hit(Entity part) {
        if (part.isSilent()) return;
        var center=part.getBoundingBox().getCenter();
        part.level().playSound(null,center.x,center.y,center.z,ARMOR_HIT.get(),SoundSource.HOSTILE,1F,1F);
    }
    private BossSounds() {}
}
