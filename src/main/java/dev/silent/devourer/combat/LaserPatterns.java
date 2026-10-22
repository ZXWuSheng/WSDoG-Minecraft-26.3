package dev.silent.devourer.combat;

import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

/** Geometric specifications measured from the user's DoG 1.2.0 reference build. */
public final class LaserPatterns {
    public enum Pattern { CAGE, CHAOS, FAN, GRID }
    /** Server chooses the actual reduced layout; rendering and damage share it. */
    public static List<Beam> combat(Pattern pattern, RandomSource rng, Vec3 eyes) {
        var all=create(pattern,rng,eyes);
        double density=dev.silent.devourer.BossConfig.LASER_DENSITY.get();
        int count=Math.max(1,(int)Math.round(all.size()*density));
        var result=new ArrayList<Beam>(count);
        for(int i=0;i<count;i++)result.add(all.get((int)((i+.5)*all.size()/count)));
        return List.copyOf(result);
    }
    public record Beam(Vec3 origin, Vec3 direction, float length, float radius) {
        public boolean big() { return radius > 0; }
        public Beam offset(Vec3 offset) { return new Beam(origin.add(offset), direction, length, radius); }
    }
    public static List<Beam> create(Pattern pattern, RandomSource rng, Vec3 targetEyes) {
        var beams = new ArrayList<Beam>();
        switch (pattern) {
            case CAGE -> {
                ring(beams, rng, 36, 40); ring(beams, rng, 18, 20);
                for (int layer = 0; layer < 3; layer++) lattice(beams, rng, 5, 9, 45, 12 + layer * 18, 90, 0, false);
            }
            case CHAOS -> {
                for (int i = 0; i < 100; i++) {
                    Vec3 source = unit(rng).scale(100), through = unit(rng).scale(rng.nextDouble() * 35);
                    add(beams, source, through.subtract(source), 220);
                }
            }
            case FAN -> {
                Vec3 aim = targetEyes.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : targetEyes.normalize();
                float yaw = (float)Math.toDegrees(Math.atan2(-aim.x, aim.z)), pitch = (float)-Math.toDegrees(Math.asin(aim.y));
                for (int row = 0; row < 7; row++) for (int col = 0; col < 13; col++)
                    add(beams, Vec3.ZERO, Vec3.directionFromRotation(pitch - 45 + row * 15, yaw - 60 + col * 10), 200);
            }
            case GRID -> {
                for (int layer = 0; layer < 9; layer++) lattice(beams, rng, 8, 5, 70, -32 + layer * 12, 250, layer * Math.PI / 4, true);
            }
        }
        int converging = pattern == Pattern.CHAOS ? 24 : 16;
        for (int i = 0; i < converging; i++) {
            Vec3 source = targetEyes.add(unit(rng).scale(70));
            add(beams, source, targetEyes.subtract(source), 160);
        }
        return List.copyOf(beams);
    }
    private static void ring(List<Beam> beams, RandomSource rng, int count, double radius) {
        double phase = rng.nextDouble() * Math.PI * 2; int gap = rng.nextInt(count);
        for (int i = 0; i < count; i++) {
            if ((i - gap + count) % count < 2) continue;
            double angle = phase + i * Math.PI * 2 / count;
            add(beams, new Vec3(Math.cos(angle) * radius, 60, Math.sin(angle) * radius), new Vec3(0, -1, 0), 150);
        }
    }
    private static void lattice(List<Beam> beams, RandomSource rng, int lanes, double spacing, double distance,
                                double height, float length, double rotation, boolean spread) {
        double phase = rng.nextDouble() * Math.PI * 2 + rotation;
        for (int set = 0; set < 2; set++) {
            double angle = phase + set * Math.PI / 2;
            Vec3 axis = new Vec3(Math.cos(angle), 0, Math.sin(angle)), across = new Vec3(-Math.sin(angle), 0, Math.cos(angle));
            for (int side = spread ? -1 : 1; side <= 1; side += 2) {
                Vec3 source = axis.scale(-distance * side).add(0, height, 0);
                for (int lane = 0; lane < lanes; lane++) {
                    Vec3 offset = across.scale((lane - (lanes - 1) / 2.0) * spacing);
                    if (spread) add(beams, source, offset.add(0, height, 0).subtract(source), length);
                    else add(beams, source.add(offset), axis.scale(side), length);
                }
            }
        }
    }
    private static Vec3 unit(RandomSource rng) {
        double y = rng.nextDouble() * 2 - 1, a = rng.nextDouble() * Math.PI * 2, r = Math.sqrt(1 - y * y);
        return new Vec3(r * Math.cos(a), y, r * Math.sin(a));
    }
    private static void add(List<Beam> beams, Vec3 origin, Vec3 direction, float length) {
        beams.add(new Beam(origin, direction.normalize(), length, 0));
    }
    private LaserPatterns() {}
}
