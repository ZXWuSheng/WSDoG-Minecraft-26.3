package dev.silent.devourer;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Values only affect presentation; safe to register without loading client classes. */
public final class ClientConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue MUSIC, CUSTOM_BAR, LOW_FLASH;
    public static final ModConfigSpec.DoubleValue MUSIC_VOLUME, ATMOSPHERE;
    static {
        var b = new ModConfigSpec.Builder();
        MUSIC = b.comment("Boss soundtrack uses Hostile Creatures and Master volume; the vanilla Music slider does not affect it.")
                .translation("wsdog.configuration.client.bossMusic").define("bossMusic", true);
        MUSIC_VOLUME = b.translation("wsdog.configuration.client.bossMusicVolume").defineInRange("bossMusicVolume", 0.8, 0.0, 1.0);
        CUSTOM_BAR = b.translation("wsdog.configuration.client.customBossBar").define("customBossBar", true);
        LOW_FLASH = b.comment("Disables decorative pulses; attack warnings remain visible.")
                .translation("wsdog.configuration.client.lowFlash").define("lowFlash", false);
        ATMOSPHERE = b.translation("wsdog.configuration.client.atmosphereStrength").defineInRange("atmosphereStrength", 1.0, 0.0, 1.0);
        SPEC = b.build();
    }
    private ClientConfig() { }
}
