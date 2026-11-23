package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;

import static dev.silent.devourer.client.RiftMesh.*;

/** Inlet viewed from below, followed by the three-beat reality crack at the phase-two launch. */
final class PhaseVortex {
    static void submit(CosmicHazardRenderer.State s, PoseStack pose, SubmitNodeCollector collector) {
        pose.pushPose();
        pose.rotateDegrees(Axis.XP, 90);
        double intake = s.intakeAt < 0 ? 0 : ease(0, 24, s.age - s.intakeAt);
        double sealed = s.sealedAt < 0 ? -1 : s.age - s.sealedAt;
        if (sealed<70) RiftMesh.submit(pose,collector,s.age,mesh -> funnel(mesh,s.age,intake,sealed));
        pose.popPose();
        if (sealed > 65) PhaseFracture.phase(pose, collector, sealed);
    }

    private static Vec3 funnelPoint(double u, double angle, double age, double intake, double closing) {
        // The outer rim tips down and the throat recedes. Three unequal waves break its silhouette.
        double warp = 1 + .043*Math.sin(3*angle + age*.028) + .031*Math.sin(5*angle - age*.017);
        double radius = (4.8 + 23*u) * warp * (1 - .76*closing);
        double depth = -10*(1-u)*(1-u) + u*(2.8*Math.sin(angle+.4) + 1.8*Math.cos(2*angle+age*.03))
                - 3.2*intake*(1-u) - 3.6*closing;
        return polar(radius,angle,depth);
    }

    private static void funnel(RiftMesh mesh, double age, double intake, double sealed) {
        double close = ease(0,65,sealed);
        double alpha = ease(0,19,age) * (1 - ease(27,70,sealed));
        if (alpha < .004) return;
        if (!mesh.glow) {
            for (int band = 0; band < 3; band++) {
                double u = band*band/9.0, v = (band+1)*(band+1)/9.0;
                int inside = band==0 ? 0x576487 : band==1 ? 0xAFC4E4 : 0xE0D4E9;
                int outside = band==0 ? 0xAFC4E4 : band==1 ? 0xE0D4E9 : 0xBDA8CD;
                Vec3 a = funnelPoint(u,0,age,intake,close), b = funnelPoint(v,0,age,intake,close);
                for (int i = 1; i <= 44; i++) {
                    double angle = TURN*i/44;
                    Vec3 nextA = funnelPoint(u,angle,age,intake,close), nextB = funnelPoint(v,angle,age,intake,close);
                    mesh.quad(a,nextA,nextB,b,inside,outside,(band==2 ? 146 : 228)*alpha);
                    if (band==0) mesh.triangle(a,nextA,new Vec3(0,0,-16),0x576487,0x333657,249*alpha);
                    a=nextA; b=nextB;
                }
            }
        }
        double spin = age*.034 + (intake > 0 ? intake*.8 : 0) + close*1.8;
        for (int arm = 0; arm < 5; arm++) {
            double offset = arm*TURN/5 + .18*Math.sin(arm*4);
            double start = .02 + .045*(arm%3);
            double end = 1.06 + .045*(arm%2);
            int hue = arm==1 || arm==4 ? 0x68DFEE : arm==3 ? 0xF36CCA : 0xCD8DEB;
            for (int j = 0; j < 32; j++) {
                double u = start+(end-start)*j/32, v = start+(end-start)*(j+1)/32;
                double a = armAngle(u,offset,spin), b = armAngle(v,offset,spin);
                double width = Math.sin(Math.PI*(j+.5)/32);
                Vec3 front = funnelPoint(u,a,age,intake,close), next = funnelPoint(v,b,age,intake,close);
                if (mesh.glow) {
                    double light = mesh.quiet ? .55 : .25+.75*Math.pow(.5+.5*Math.cos(u*9+age*.105+arm*2),3);
                    mesh.stroke(front,next,.15+.45*width,.15+.41*width,hue,alpha*(32+115*light)*width);
                    mesh.stroke(front,next,.10,.07,0xE3DAF9,alpha*146*light*width);
                } else {
                    // Stationary gas is dark. Each blade twists across it with its own leading edge.
                    Vec3 wake = funnelPoint(u,a+width*.26,age,intake,close);
                    Vec3 nextWake = funnelPoint(v,b+width*.26,age,intake,close);
                    mesh.quad(wake,nextWake,next,front,0xA79CC2,arm%2==0 ? 0xEDB9EE : 0xADDEED,212*alpha*width);
                }
            }
        }
        for (int i = 0; mesh.glow && i < mesh.motes; i++) {
            double travel = cycle(age/(53 + 4*(i%5)) + i*.618);
            double u = 1.28 - 1.26*travel;
            double a = armAngle(u,i*2.4,spin);
            Vec3 pos = funnelPoint(u,a,age,intake,close).add(0,0,1.1+3*u);
            Vec3 tail=funnelPoint(u+.042,armAngle(u+.042,i*2.4,spin),age,intake,close).add(0,0,1.1+3*u);
            mesh.stroke(tail,pos,.04,.22,i%3==0 ? 0x8FE8FA : 0xE2A0E3,alpha*208*Math.sin(Math.PI*travel));
        }
    }

    private static double armAngle(double u, double origin, double spin) {
        return origin + spin + 4.9*Math.log(.20+u) + .16*Math.sin(u*7+origin);
    }

    private PhaseVortex() {}
}
