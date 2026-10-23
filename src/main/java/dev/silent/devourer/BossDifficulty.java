package dev.silent.devourer;

/** Encounter-local presets. Selecting one never edits the server's global config. */
public enum BossDifficulty {
    NORMAL("normal"), STANDARD("standard"), HARD("hard"), INFERNO("inferno");

    public final String key;
    BossDifficulty(String key) { this.key = key; }
    public String translation() { return "difficulty.wsdog." + key; }
    public static BossDifficulty byId(int id) { return id >= 0 && id < values().length ? values()[id] : NORMAL; }

    public Stats snapshot() {
        return switch (this) {
            // The actual 0.2.5 vanilla-equipment baseline, with native health retained.
            case NORMAL -> new Stats(1000, 16, 4, 7, 12, 2, .2F, 1);
            case STANDARD -> new Stats(2000, 24, 6, 10, 18, 2, .3F, 1);
            case HARD, INFERNO -> {
                boolean intense = this == INFERNO || BossConfig.CHALLENGE.get();
                float damage = intense ? 1.25F : 1;
                yield new Stats(BossConfig.HEALTH.get().floatValue() * (this == INFERNO ? 2 : 1),
                        BossConfig.HEAD_DAMAGE.get().floatValue() * damage,
                        BossConfig.BODY_DAMAGE.get().floatValue() * damage,
                        BossConfig.FIREBALL_DAMAGE.get().floatValue() * damage,
                        BossConfig.LASER_DAMAGE.get().floatValue() * damage,
                        BossConfig.BURN_DAMAGE.get().floatValue() * (this == INFERNO ? 4F / 3 : 1),
                        BossConfig.BODY_DAMAGE_TAKEN.get().floatValue(), intense ? .85F : 1);
            }
        };
    }

    public record Stats(float health, float head, float body, float fireball, float laser,
                        float burn, float bodyTaken, float tempo) {
        public float[] values() { return new float[]{health, head, body, fireball, laser, burn, bodyTaken, tempo}; }
        public static Stats from(float[] v) { return new Stats(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7]); }
    }
}
