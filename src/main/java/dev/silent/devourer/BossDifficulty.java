package dev.silent.devourer;

/** Encounter-local presets. Selecting one never edits the server's global config. */
public enum BossDifficulty {
    NORMAL("normal"), STANDARD("standard"), HARD("hard"), INFERNO("inferno");

    public final String key;
    BossDifficulty(String key) { this.key = key; }
    public String translation() { return "difficulty.wsdog." + key; }
    public static BossDifficulty byId(int id) { return id >= 0 && id < values().length ? values()[id] : NORMAL; }

    public float phaseTwoDamageMultiplier() { return this == INFERNO ? 1.5F : 1.35F; }
    public float phaseTwoBurnMultiplier() { return this == INFERNO ? 1 : .7F; }
    public double phaseTwoSpeedMultiplier() { return this == INFERNO ? 1.3 : 1.25; }

    public Stats snapshot() {
        return switch (this) {
            // Vanilla iron equipment and 20 player HP; body hits must remain useful.
            case NORMAL -> new Stats(300, 6, 2, 3, 4, .25F, .75F, 1);
            case STANDARD -> new Stats(800, 10, 3, 5, 7, .5F, .65F, 1);
            case HARD, INFERNO -> {
                boolean intense = this == INFERNO || BossConfig.CHALLENGE.get();
                // Preserve the existing configured Inferno exactly; only Hard scales down.
                float reduction = this == HARD ? .5F : 1;
                float damage = (intense ? 1.25F : 1) * reduction;
                yield new Stats(BossConfig.HEALTH.get().floatValue() * (this == INFERNO ? 2 : .5F),
                        BossConfig.HEAD_DAMAGE.get().floatValue() * damage,
                        BossConfig.BODY_DAMAGE.get().floatValue() * damage,
                        BossConfig.FIREBALL_DAMAGE.get().floatValue() * damage,
                        BossConfig.LASER_DAMAGE.get().floatValue() * damage,
                        BossConfig.BURN_DAMAGE.get().floatValue() * (this == INFERNO ? 4F / 3 : .5F),
                        Math.min(1, BossConfig.BODY_DAMAGE_TAKEN.get().floatValue() * (this == HARD ? 1.5F : 1)), intense ? .85F : 1);
            }
        };
    }

    public record Stats(float health, float head, float body, float fireball, float laser,
                        float burn, float bodyTaken, float tempo) {
        public float[] values() { return new float[]{health, head, body, fireball, laser, burn, bodyTaken, tempo}; }
        public static Stats from(float[] v) { return new Stats(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7]); }
    }
}
