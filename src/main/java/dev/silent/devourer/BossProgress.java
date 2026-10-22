package dev.silent.devourer;

import net.minecraft.server.level.ServerPlayer;

public final class BossProgress {
    public static void award(ServerPlayer player, String path) {
        var advancement = player.level().getServer().getAdvancements().get(DevourerMod.id(path));
        if (advancement != null) player.getAdvancements().award(advancement, "completed");
    }
    private BossProgress() { }
}
