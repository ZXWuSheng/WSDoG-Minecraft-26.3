package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static dev.silent.devourer.client.RiftMesh.*;

/** A fault in world space. Each tip follows connected joints, including across the launch handoff. */
final class PhaseFracture {
    static final int LAUNCH = 188;
    // The phase inlet is above the target. Keep the fault inclined toward the arena beneath it.
    private static final Vec3 PHASE_NORMAL = new Vec3(.24, -.91, .34).normalize();

    private record Joint(int parent, int arrival, Vec3 pos, double width) {
        Joint(int parent, int arrival, double x, double y, double z, double width) {
            this(parent, arrival, new Vec3(x, y, z), width);
        }
    }

    private static final Joint[] JOINTS = {
            new Joint(-1, 110, 0, 0, 0, .60),
            // Two unequal breaks leave the impact point on the first beat.
            new Joint(0, 112, 1.9, 1, -.2, .57),
            new Joint(1, 115, 1.4, 3.1, .5, .51),
            new Joint(2, 118, 5.1, 5.2, .8, .48),
            new Joint(3, 122, 4.5, 8, .4, .42),
            new Joint(0, 115, -2.1, -.3, .4, .54),
            new Joint(5, 119, -3.2, -3.1, .2, .50),
            new Joint(6, 123, -7, -4, 1.3, .45),
            // Dormant bends reopen individually on the second beat.
            new Joint(2, 133, -1.8, 5.6, -.7, .31),
            new Joint(4, 134, 8.5, 9.3, 1.4, .39),
            new Joint(9, 138, 9.1, 13.2, 1.9, .34),
            new Joint(4, 141, 2.3, 10.9, -.8, .23),
            new Joint(7, 132, -6.4, -6.5, .6, .42),
            new Joint(12, 136, -11, -8.8, 1.9, .37),
            new Joint(6, 140, -5.2, -.9, -.7, .32),
            new Joint(14, 144, -9.1, -.2, -1.4, .26),
            new Joint(8, 142, -2.4, 9.1, -1.8, .24),
            new Joint(3, 147, 9.3, 4.5, -1.2, .28),
            // The third beat travels down some old splits and across others.
            new Joint(10, 173, 13.7, 14.6, 2.5, .32),
            new Joint(18, 178, 15.3, 19.6, 1.9, .26),
            new Joint(13, 172, -10.4, -12.2, 1.4, .32),
            new Joint(20, 177, -16.4, -14.1, 2.3, .27),
            new Joint(15, 175, -11.2, 3.4, -2, .23),
            new Joint(22, 181, -16.1, 2.7, -2.9, .19),
            new Joint(16, 176, -6.7, 10.8, -1.8, .21),
            new Joint(24, 182, -6.9, 15.1, -3.4, .17),
            new Joint(17, 174, 11.2, 1.3, -2.2, .25),
            new Joint(26, 180, 16, 2.1, -2.7, .21),
            new Joint(12, 177, -3.4, -8.1, -1.1, .22),
            new Joint(28, 184, -3.7, -13.7, -1.8, .18),
            new Joint(9, 183, 11.5, 8.4, .7, .16),
            // Only these terminal splinters lengthen when the Devourer breaks through.
            new Joint(19, 193, 19.8, 21.2, 2.7, .17),
            new Joint(21, 192, -17.6, -18.5, 3, .19),
            new Joint(23, 195, -18.5, 6.6, -3.1, .13),
            new Joint(27, 194, 19.7, -.9, -3.6, .15),
            new Joint(21, 199, -21.7, -13.8, 1.6, .13),
            new Joint(25, 198, -10.6, 17.8, -3.8, .12),
            new Joint(29, 197, -.4, -16.8, -2.8, .12)
    };

    private record Seam(Joint from, Joint to, Vec3 side, double start, double distance, int tint) {}
    private static final Seam[] SEAMS = buildSeams();

    private static Seam[] buildSeams() {
        Seam[] seams = new Seam[JOINTS.length - 1];
        double[] distances = new double[JOINTS.length];
        for (int i = 1; i < JOINTS.length; i++) {
            Joint tip = JOINTS[i], base = JOINTS[tip.parent];
            Vec3 delta = tip.pos.subtract(base.pos);
            distances[i] = distances[tip.parent] + delta.length();
            double start = Math.max(base.arrival, tip.arrival - Mth.clamp(delta.length() / 1.15, 2, 5));
            int tint = tip.pos.z < 0 ? 0x85DBEC : 0xE99CD8;
            seams[i-1] = new Seam(base, tip, new Vec3(-delta.y, delta.x, 0).normalize(), start, distances[i], tint);
        }
        return seams;
    }

    static void phase(PoseStack pose, SubmitNodeCollector collector, double time) {
        pose.pushPose();
        faceOut(pose, PHASE_NORMAL);
        RiftMesh.submit(pose, collector, time, mesh -> {
            cracks(mesh, time, 1);
            inflow(mesh, time);
            if (time >= LAUNCH) sparks(mesh, time - LAUNCH, 3);
        });
        pose.popPose();
    }

    static void beat(PoseStack pose, SubmitNodeCollector collector, double age, int beat) {
        if (age >= 17) return;
        pose.pushPose();
        faceOut(pose, PHASE_NORMAL);
        RiftMesh.submit(pose, collector, age, mesh -> sparks(mesh, age, beat-1));
        pose.popPose();
    }

    static void combatRift(CosmicHazardRenderer.State state, PoseStack pose, SubmitNodeCollector collector) {
        Vec3 normal = state.direction.lengthSqr() < 1.e-6 ? PHASE_NORMAL : state.direction.normalize();
        pose.pushPose();
        faceOut(pose, normal);
        pose.rotateDegrees(Axis.ZP, (int) (state.seed % 180));
        pose.scale(.48F, .48F, .48F);
        double time = Math.min(185, 110 + state.age * 3.4);
        double opacity = 1 - ease(state.lifetime - 12, state.lifetime, state.age);
        RiftMesh.submit(pose, collector, state.age, mesh -> cracks(mesh, time, opacity));
        pose.popPose();
    }

    private static void cracks(RiftMesh mesh, double time, double opacity) {
        for (Seam seam : SEAMS) {
            if (time <= seam.start) continue;
            Joint end = seam.to;
            double reveal = ease(seam.start, end.arrival, time);
            double wave = time - LAUNCH - seam.distance / 1.65;
            double fade = opacity * (1 - ease(5, 27, wave));
            if (fade < .01) continue;
            Vec3 a = seam.from.pos, b = reveal == 1 ? end.pos : a.lerp(end.pos, reveal);
            double wa = Math.min(seam.from.width, end.width * 1.32), wb = Mth.lerp(reveal, wa, end.width);
            Vec3 lipA = seam.side.scale(wa), lipB = seam.side.scale(wb);
            if (!mesh.glow) {
                mesh.stroke(a, b, wa*1.32, wb*1.32, 0x242237, 227*fade);
                continue;
            }
            double hot = 1 - ease(end.arrival, end.arrival+7, time);
            double light = mesh.quiet ? .28 : Math.max(hot, 1 - ease(0, 5, Math.abs(wave)));
            Vec3 leftA = a.add(lipA), leftB = b.add(lipB);
            mesh.stroke(leftA, leftB, wa*.57, wb*.51, seam.tint, (131+73*light)*fade);
            mesh.stroke(a.subtract(lipA), b.subtract(lipB), wa*.29, wb*.24, 0xA9A4E3, 127*fade);
            mesh.stroke(leftA, leftB, wa*.24, wb*.19, 0xF4E6FA, (138+77*light)*fade);
            if (hot > .01 && !mesh.quiet) {
                mesh.stroke(leftA.lerp(leftB,.70), leftB, wb*.76, wb*.19, 0xDCF6FA, 178*hot*fade);
            }
        }
    }

    // Separate packets follow curved paths into the breach, with no single disc scaling in the sky.
    private static void inflow(RiftMesh mesh, double time) {
        if (!mesh.glow || time >= LAUNCH) return;
        double envelope = ease(65, 94, time) * (1 - ease(172, LAUNCH, time));
        for (int i = 0; i < 11; i++) {
            double t = cycle((time - 65) / (46 + i%4*5) + i*.61803);
            double alpha = envelope * Math.sin(Math.PI*t);
            Vec3 a = inflowPoint(i,t);
            for (int j = 1; j <= 4; j++) {
                Vec3 b = inflowPoint(i, t+j*.018);
                mesh.stroke(a,b,.09+j*.026,.11+j*.026,i%3==0 ? 0x9BDDEB : 0xD9B0E8,171*alpha);
                a=b;
            }
        }
    }

    private static Vec3 inflowPoint(int i, double t) {
        double angle = i*2.39996 + t*(1.3+.14*(i%3));
        return polar(1.2 + (13+i%5)*Math.pow(Math.max(0,1-t),1.35), angle, -2+t*3+Math.sin(angle)*1.6);
    }

    private static final int[][] SPARK_ROOTS = {{0}, {4,7,2}, {10,13,15,17}, {0,2,5,7,9,14,12}};

    private static void sparks(RiftMesh mesh, double age, int beat) {
        if (!mesh.glow) return;
        int[] roots = SPARK_ROOTS[beat];
        double limit = beat == 3 ? 30 : 17;
        for (int i = 0; i < mesh.motes; i++) {
            double t = (age - i%4) / limit;
            if (t <= 0 || t >= 1) continue;
            Vec3 origin = JOINTS[roots[i % roots.length]].pos;
            double angle = 2.39996*i + beat*.74;
            Vec3 velocity = polar(4.3+i%5*1.6, angle, 2.4+(i%3)*1.8).scale(beat==3 ? 1.65 : .72);
            Vec3 head = origin.add(velocity.scale(t*(2-t))).add(0,-2*t*t,1.6*t*t);
            Vec3 tail = head.subtract(velocity.scale(.08*(1-t)));
            mesh.stroke(tail,head,.045,.16, i%3==0 ? 0xAEEDFA : 0xE8BBE9, 218*(1-t));
        }
    }

    private PhaseFracture() {}
}
