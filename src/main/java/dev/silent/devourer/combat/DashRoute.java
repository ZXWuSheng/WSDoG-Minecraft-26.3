package dev.silent.devourer.combat;

import dev.silent.devourer.entity.DevourerEntity;
import net.minecraft.world.phys.Vec3;

/** A dash commits to this server-side route at the start of its wind-up. */
public record DashRoute(Vec3 origin, Vec3 displacement, double speed) {
    public static DashRoute plan(DevourerEntity boss, Vec3 origin, Vec3 target, double speed, double reach) {
        Vec3 direction = target.subtract(origin).normalize();
        if (direction.lengthSqr() < 1e-6) direction = new Vec3(0, 0, 1);
        Vec3 delta = direction.scale(reach), end = origin.add(delta), clipped = boss.clampBattlePosition(end);
        // Stop at the first boundary along the line; component clamping would bend the route.
        double fraction = 1;
        if (Math.abs(delta.x) > 1e-6) fraction = Math.min(fraction, (clipped.x - origin.x) / delta.x);
        if (Math.abs(delta.y) > 1e-6) fraction = Math.min(fraction, (clipped.y - origin.y) / delta.y);
        if (Math.abs(delta.z) > 1e-6) fraction = Math.min(fraction, (clipped.z - origin.z) / delta.z);
        return new DashRoute(origin, delta.scale(Math.max(0, fraction)), speed);
    }
    public Vec3 direction() { return displacement.normalize(); }
    public int duration() { return Math.max(1, (int)Math.ceil(displacement.length() / speed)); }
    public Vec3 position(int tick) { return origin.add(direction().scale(Math.min(displacement.length(), Math.max(0, tick) * speed))); }
}
