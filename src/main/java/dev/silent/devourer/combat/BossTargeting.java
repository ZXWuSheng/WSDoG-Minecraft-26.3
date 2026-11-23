package dev.silent.devourer.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Stable player selection without a player-list allocation/sort every tick. */
public final class BossTargeting {
    public static final double RIFT_DISTANCE_SQR = 512.0 * 512.0;
    private ServerPlayer current;
    private int nextScan, lastSwitch;

    public ServerPlayer select(ServerLevel level, Vec3 origin, int now, boolean routeLocked) {
        if (current != null && !valid(level, current)) current = null;
        double currentDistance = current == null ? Double.POSITIVE_INFINITY : current.distanceToSqr(origin);
        boolean needsRift = currentDistance > RIFT_DISTANCE_SQR;
        if (current != null && (routeLocked || (!needsRift && now < nextScan))) return current;
        nextScan = now + 20;

        ServerPlayer nearest = current;
        double nearestDistance = currentDistance;
        for (var player : level.players()) {
            if (player == current || !valid(level, player)) continue;
            double distance = player.distanceToSqr(origin);
            if (nearest == null || (nearest.isCreative() && !player.isCreative())
                    || (nearest.isCreative() == player.isCreative() && distance < nearestDistance)) {
                nearest = player;
                nearestDistance = distance;
            }
        }
        if (nearest != current && (current == null || current.isCreative() != nearest.isCreative() || needsRift
                || (now - lastSwitch >= 100 && nearestDistance < currentDistance * .4225))) {
            current = nearest;
            lastSwitch = now;
        }
        return current;
    }
    private static boolean valid(ServerLevel level,ServerPlayer p) {
        return p.level()==level&&!p.isRemoved()&&p.isAlive()&&!p.isSpectator()
                &&level.getServer().getPlayerList().getPlayer(p.getUUID())==p;
    }
}
