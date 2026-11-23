package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.silent.devourer.entity.SummoningRitual;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;

import static dev.silent.devourer.client.RiftMesh.*;

/** An asymmetrical fault. Branches advance along fixed paths, then banks peel towards the viewer. */
final class SkyRift {
    private static final Vec3[] FAULT = {
            new Vec3(-9,-25,-1), new Vec3(-5,-20,0), new Vec3(-6,-16,1), new Vec3(-2,-12,0),
            new Vec3(-3,-7,1), new Vec3(1,-3,0), new Vec3(-1,1,0), new Vec3(3,6,1),
            new Vec3(2,11,0), new Vec3(6,14,-1), new Vec3(5,19,0), new Vec3(9,24,-1)
    };
    private record Branch(int root, int side, float tick, Vec3[] path) {}
    private static final Branch[] BRANCHES = {
            branch(5,-1,154, -4,-1, -7,2, -12,1, -17,5, -23,6),
            branch(4,-1,200, -2,-4, -7,-4, -10,-9, -15,-11),
            branch(6, 1,159, 4,2, 8,1, 11,5, 16,5, 22,10),
            branch(8,-1,205, -4,2, -5,7, -11,10, -12,16),
            branch(3, 1,245, 4,1, 6,-3, 12,-4, 17,-9),
            branch(9, 1,261, 3,3, 7,3, 9,8, 14,12),
            branch(1,-1,298, -4,0, -6,-5, -10,-7),
            branch(7,-1,303, -5,-1, -8,3, -13,3)
    };

    private static Branch branch(int root, int side, int tick, int... xy) {
        Vec3[] points = new Vec3[1 + xy.length / 2];
        points[0] = Vec3.ZERO;
        for (int i = 1; i < points.length; i++)
            points[i] = new Vec3(xy[2*i-2], xy[2*i-1], -.35 * i);
        return new Branch(root, side, tick, points);
    }

    static void submit(PoseStack pose, SubmitNodeCollector collector, float age, float closing) {
        if (age < 112 || closing >= 1) return;
        pose.pushPose();
        faceOut(pose, SummoningRitual.SKY_DIRECTION.scale(-1));
        RiftMesh.submit(pose, collector, age, mesh -> draw(mesh, age, closing));
        pose.popPose();
    }

    private static Vec3 lip(int index, int side, double age, double closing) {
        double u = index / (FAULT.length - 1.0);
        double belly = Math.pow(Math.sin(Math.PI * u), .9);
        double delay = 18 * Math.abs(u - .5) + 3 * Math.sin(index * 2.2 + side);
        double spread = .075 * ease(292 + delay, 336 + delay, age) + .925 * ease(354 + delay, 389 + delay, age);
        double latch = 1 - ease(.10 + .38 * belly, .64 + .35 * belly, closing);
        double reach = belly * spread * latch;
        return FAULT[index].add(side * reach * (12.8 + 1.35 * Math.sin(index * 2.4 + side)),
                reach * (side * 1.4 + .55 * Math.sin(age * .045 + index)),
                reach * (1.1 + 1.2 * Math.sin(index + side + age * .035)));
    }

    private static void draw(RiftMesh mesh, double age, double closing) {
        double alpha = (1 - ease(.61, 1, closing)) * ease(112, 130, age);
        for (int i = 0; i < FAULT.length - 1; i++) {
            double u = (i + .5) / (FAULT.length - 1);
            double spreadAt = 116 + 158 * Math.pow(Math.abs(2*u - 1), 1.35);
            double reveal = ease(spreadAt, spreadAt + 17, age);
            if (reveal == 0) continue;
            for (int side = -1; side <= 1; side += 2) {
                Vec3 a = lip(i, side, age, closing), b = lip(i+1, side, age, closing);
                if (u < .5) a = b.lerp(a, reveal);
                else b = a.lerp(b, reveal);
                int rim = side < 0 ? 0x66DEEF : 0xCC85FF;
                double peeled = Math.abs(a.x - FAULT[i].x) * ease(330, 364, age);
                if (!mesh.glow) {
                    Vec3 innerA = FAULT[i].add(0,0,-7), innerB = FAULT[i+1].add(0,0,-7);
                    mesh.quad(innerA, innerB, b, a, 0xB9C0CB, side < 0 ? 0xCBF0F4 : 0xEBDCFF, 252 * reveal * alpha);
                    Vec3 backA = a.add(-side * peeled * .17, 0, -2.4), backB = b.add(-side * peeled * .17, 0, -2.4);
                    mesh.quad(a, b, backB, backA, 0xA7B4BF, 0x657B93, 240 * alpha);
                }
                Vec3 mid = a.lerp(b,.52);
                // Each triangular plate hinges at its own lip, with a glancing highlight on one face.
                double fold = ease(350 + (i % 4)*6, 393 + (i % 3)*5, age) * (1 - closing);
                Vec3 tip = mid.add(side * (2.3 + (i*3 % 5)) * Math.cos(fold * 1.08),
                        (i % 3 - 1) * 2.1, Math.sin(fold * 1.35) * (3 + i % 4));
                if (mesh.glow) {
                    double light = mesh.quiet ? .55 : .35 + .65 * Math.pow(.5 + .5 * Math.cos(u*11 - age*.076 + side), 4);
                    mesh.stroke(a,b,.65,.38,rim,68 * alpha);
                    mesh.stroke(a,b,.19,.13,side < 0 ? 0xCBFCFF : 0xF8DAFF,(120 + 100*light) * alpha);
                    mesh.stroke(mid,tip,.19,.015,rim,105 * fold * alpha);
                    double foldDepth = .71 + .12*Math.sin(u*8 + side + age*.025);
                    Vec3 deepA=FAULT[i].lerp(a,foldDepth).add(0,0,-3.2);
                    Vec3 deepB=FAULT[i+1].lerp(b,foldDepth).add(0,0,-3.2);
                    mesh.stroke(deepA,deepB,.12,.045,rim,145*light*fold*alpha);
                } else {
                    mesh.triangle(a,b,tip,side < 0 ? 0x8EC5CC : 0xCCA7C5,0x657086,211 * fold * alpha);
                    mesh.stroke(a,b,.54,.28,0x100E23,230 * alpha);
                }
            }
        }
        for (Branch branch : BRANCHES) {
            Vec3 origin = lip(branch.root, branch.side, age, closing);
            for (int j = 1; j < branch.path.length; j++) {
                double start = branch.tick + (j-1)*5;
                double growth = ease(start, start+7, age);
                if (growth == 0) break;
                Vec3 a = origin.add(branch.path[j-1]), b = a.lerp(origin.add(branch.path[j]), growth);
                double width = (1.0 - .78*j/branch.path.length) * (mesh.glow ? .16 : .43);
                mesh.stroke(a,b,width,width*.58,mesh.glow ? 0xA9A0E7 : 0x110B22,(mesh.glow ? 183 : 240)*alpha);
                if (mesh.glow && !mesh.quiet) {
                    double spark = 1 - ease(start+4,start+17,age);
                    mesh.stroke(a.lerp(b,.65),b,.37,.09,0xDCFBFF,200*spark*alpha);
                }
            }
        }
        for (int i = 0; mesh.glow && i < mesh.motes; i++) {
            double t = cycle((age - 350) / (49 + i%4*7) + i*.618);
            double angle = i*2.39996 + t*(i%2==0 ? .29 : -.35);
            Vec3 pos = polar(12 + 12*t, angle, 1 + 10*t*t);
            pos = pos.add(0, pos.y*.38, 0);
            double opacity = 218*alpha*ease(350,390,age)*Math.sin(Math.PI*t);
            Vec3 trail=pos.subtract(polar(.6+1.6*(1-t),angle+.38, .9));
            mesh.stroke(trail,pos,.035,.14,i%3==0 ? 0x80EAFF : 0xCD97FF,opacity);
        }
    }

    private SkyRift() {}
}
