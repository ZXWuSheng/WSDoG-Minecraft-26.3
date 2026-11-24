package dev.silent.devourer;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class BossConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue HEALTH;
    public static final ModConfigSpec.IntValue BODY_SEGMENTS;
    public static final ModConfigSpec.DoubleValue HEAD_DAMAGE;
    public static final ModConfigSpec.DoubleValue BODY_DAMAGE;
    public static final ModConfigSpec.DoubleValue FIREBALL_DAMAGE;
    public static final ModConfigSpec.DoubleValue LASER_DAMAGE;
    public static final ModConfigSpec.DoubleValue BURN_DAMAGE;
    public static final ModConfigSpec.DoubleValue BODY_DAMAGE_TAKEN;
    public static final ModConfigSpec.DoubleValue ARMOR_WEAR_LIMIT;
    public static final ModConfigSpec.IntValue LASER_WARNING_TICKS;
    public static final ModConfigSpec.DoubleValue LASER_DENSITY;
    public static final ModConfigSpec.IntValue ABANDON_TICKS;
    public static final ModConfigSpec.IntValue DIMENSION_RETURN_TICKS;
    public static final ModConfigSpec.BooleanValue CHALLENGE;
    public static final ModConfigSpec.BooleanValue REQUIRE_OPEN_SKY;
    public static final ModConfigSpec.DoubleValue DRAGON_DROP_CHANCE;
    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.translation("wsdog.configuration.boss").push("boss");
        HEALTH = b.comment("Endgame tuning baseline: Hard uses half this real solo health; Inferno keeps twice this. Normal/Standard are fixed. Multiplayer scales each tier.")
                .translation("wsdog.configuration.boss.health").defineInRange("health", 6000.0, 40.0, 100000.0);
        BODY_SEGMENTS = b.comment("Number of body segments, excluding head and tail.")
                .translation("wsdog.configuration.boss.bodySegments").defineInRange("bodySegments", 24, 2, 48);
        HEAD_DAMAGE = b.comment("Endgame direct-damage baseline: Hard uses x0.5 (challenge adds x1.25); Inferno keeps x1.25.")
                .translation("wsdog.configuration.boss.headContactDamage").defineInRange("headContactDamage", 100.0, 0.0, 1000.0);
        BODY_DAMAGE = b.translation("wsdog.configuration.boss.bodyContactDamage").defineInRange("bodyContactDamage", 12.0, 0.0, 1000.0);
        FIREBALL_DAMAGE = b.comment("Phase-one direct damage before difficulty and player defenses.")
                .translation("wsdog.configuration.boss.fireballDamage").defineInRange("fireballDamage", 40.0, 0.0, 1000.0);
        LASER_DAMAGE = b.comment("Phase-one beam damage; the large beam multiplies this by 1.75.")
                .translation("wsdog.configuration.boss.laserDamage").defineInRange("laserDamage", 60.0, 0.0, 1000.0);
        BURN_DAMAGE = b.comment("Magic damage per successful burn pulse over five seconds. All boss damage shares a 20-tick interval per player. Hard x0.5 (phase two x0.7), Inferno x4/3.")
                .translation("wsdog.configuration.boss.burnDamage").defineInRange("burnDamage", 3.0, 0.0, 100.0);
        BODY_DAMAGE_TAKEN = b.comment("Body damage received baseline after attack normalization. Hard x1.5 (capped at 1), Inferno unchanged. Head and tail take full damage.")
                .translation("wsdog.configuration.boss.bodyDamageTaken").defineInRange("bodyDamageTaken", .4, 0.0, 1.0);
        ARMOR_WEAR_LIMIT = b.comment("Maximum durability loss per armor piece from one boss hit, before Unbreaking. Does not change health damage.")
                .translation("wsdog.configuration.boss.armorWearLimit").defineInRange("armorWearLimit", 2.0, 0.0, 20.0);
        LASER_WARNING_TICKS = b.comment("Base laser telegraph duration before phase/health multipliers.")
                .translation("wsdog.configuration.boss.laserWarningTicks").defineInRange("laserWarningTicks", 24, 12, 120);
        LASER_DENSITY = b.comment("Actual beam density, shared by server damage and client rendering.")
                .translation("wsdog.configuration.boss.laserDensity").defineInRange("laserDensity", .25, .15, 1.0);
        ABANDON_TICKS = b.comment("Ticks without a valid player anywhere in this dimension before retreating.")
                .translation("wsdog.configuration.boss.abandonTicks").defineInRange("abandonTicks", 200, 40, 1200);
        DIMENSION_RETURN_TICKS = b.comment("Grace period when combatants temporarily leave this dimension; attacks stop while waiting.")
                .translation("wsdog.configuration.boss.dimensionReturnTicks").defineInRange("dimensionReturnTicks", 1200, 200, 6000);
        CHALLENGE = b.comment("Optional Hard-tier boost: 25% more direct damage and 0.85 attack intervals. Inferno already includes this once. Normal/Standard ignore it. Not the Terraria Infernum addon.")
                .translation("wsdog.configuration.boss.challenge").define("challenge", false);
        REQUIRE_OPEN_SKY = b.translation("wsdog.configuration.boss.requireOpenSky").define("requireOpenSky", true);
        b.pop();
        DRAGON_DROP_CHANCE = b.comment("Chance per credited Ender Dragon defeat; one reusable summon, delivered to the killer.")
                .translation("wsdog.configuration.dragonSummonDropChance").defineInRange("dragonSummonDropChance", .25, 0, 1);
        SPEC = b.build();
    }
    private BossConfig() {}
}
